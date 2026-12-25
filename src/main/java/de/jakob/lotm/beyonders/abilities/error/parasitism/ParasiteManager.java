package de.jakob.lotm.beyonders.abilities.error.parasitism;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.FlameDevil.BloodlineFilthFlameSpiritAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.error.handler.DeceitHandler;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.abilities.twilight_giant.handlers.TwilightAging;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.shapeShifting.NameUtils;
import de.jakob.lotm.util.shapeShifting.ShapeShiftingUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ParasiteManager {

    public static final int COLOR = 0x4742c9;
    public static final int WARN_COLOR = 0xbf3232;
    private static final String[] PURIFYING_FLAGS = {"purification", "purification_holy", "cleansing"};
    private static final Random RANDOM = new Random();

    static final Set<UUID> CONSUMING = new HashSet<>();

    private ParasiteManager() {
    }


    public static ParasiteState state(Player player) {
        return player.getData(ModAttachments.PARASITE_STATE);
    }

    public static void sync(ServerPlayer player) {
        player.syncData(ModAttachments.PARASITE_STATE);
    }

    public static void bar(ServerPlayer player, String key, int color, Object... args) {
        AbilityUtil.sendActionBar(player, Component.translatable(key, args).withColor(color));
    }

    @Nullable
    static ServerLevel levelByName(MinecraftServer server, String dim) {
        ResourceLocation id = ResourceLocation.tryParse(dim);
        if (id == null) return null;
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    @Nullable
    static LivingEntity findLiving(MinecraftServer server, @Nullable ServerLevel preferred, @Nullable UUID id) {
        if (id == null) return null;
        if (preferred != null && preferred.getEntity(id) instanceof LivingEntity living && !living.isRemoved()) return living;
        for (ServerLevel level : server.getAllLevels()) {
            if (level == preferred) continue;
            if (level.getEntity(id) instanceof LivingEntity living && !living.isRemoved()) return living;
        }
        return null;
    }

    static GameType restoreMode(int id) {
        GameType type = id < 0 ? GameType.SURVIVAL : GameType.byId(id);
        return type == GameType.SPECTATOR ? GameType.SURVIVAL : type;
    }

    static Vec3 safeSpot(ServerLevel level, Vec3 near) {
        var dims = EntityType.PLAYER.getDimensions();
        for (int dy = 0; dy <= 2; dy++) {
            for (int r = 0; r <= 2; r++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        Vec3 candidate = new Vec3(near.x + dx, Math.floor(near.y) + dy, near.z + dz);
                        AABB box = dims.makeBoundingBox(candidate);
                        if (level.noCollision(box)) return candidate;
                    }
                }
            }
        }
        return near;
    }

    @Nullable
    public static LivingEntity getHost(ServerPlayer player) {
        ParasiteState state = state(player);
        if (!state.isHidden()) return null;
        return findLiving(player.server, player.serverLevel(), state.hostId);
    }

    public static boolean tryParasitize(ServerPlayer player, LivingEntity target) {
        ParasiteState state = state(player);
        long now = player.serverLevel().getGameTime();
        if (now < state.parasitizeReadyAt) {
            bar(player, "ability.lotmcraft.parasitism.recovering", WARN_COLOR, (state.parasitizeReadyAt - now + 19) / 20);
            return false;
        }

        switch (ParasiteRules.check(player, target)) {
            case INVALID -> {
                bar(player, "ability.lotmcraft.parasitism.invalid_target", WARN_COLOR);
                return false;
            }
            case ALREADY_HOST -> {
                bar(player, "ability.lotmcraft.parasitism.occupied", WARN_COLOR);
                return false;
            }
            case IMMUNE -> {
                bar(player, "ability.lotmcraft.parasitism.immune", WARN_COLOR);
                return false;
            }
            case BUSY -> {
                bar(player, "ability.lotmcraft.parasitism.busy", WARN_COLOR);
                return false;
            }
            default -> {
            }
        }

        int seq = BeyonderData.getSequence(player);
        if (BloodlineFilthFlameSpiritAbility.shieldSpirit(seq, player, target)) {
            bar(player, "ability.lotmcraft.parasitism.burned", WARN_COLOR);
            return false;
        }

        float chance = ParasiteRules.entryChance(seq, ParasiteRules.sequenceOf(target), false);
        if (RANDOM.nextFloat() >= chance) {
            state.parasitizeReadyAt = now + ParasiteRules.FAIL_COOLDOWN;
            alertTarget(target, player);
            player.serverLevel().playSound(null, target.blockPosition(), SoundEvents.SILVERFISH_HURT, SoundSource.PLAYERS, 0.8f, 0.6f);
            bar(player, "ability.lotmcraft.parasitism.resisted", WARN_COLOR, target.getDisplayName());
            return false;
        }

        enter(player, target);
        return true;
    }

    static void alertTarget(LivingEntity target, LivingEntity parasite) {
        if (target instanceof ServerPlayer targetPlayer) {
            AbilityUtil.sendActionBar(targetPlayer, Component.translatable("ability.lotmcraft.parasitism.target_alert").withColor(WARN_COLOR));
            targetPlayer.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false, true));
        } else if (target instanceof Mob mob && !AllyUtil.areAllies(parasite, mob) && parasite.level() == mob.level()) {
            mob.setTarget(parasite);
        }
    }

    private static void enter(ServerPlayer player, LivingEntity host) {
        ParasiteState state = state(player);
        if (state.vessel) abandonVessel(player, false);

        ToggleAbility.cleanUp(player.serverLevel(), player);
        player.stopRiding();
        player.ejectPassengers();

        state.savedGameMode = player.gameMode.getGameModeForPlayer().getId();
        state.hostId = host.getUUID();
        state.stage = ParasiteStage.INITIAL;
        state.transformTicks = 0;
        state.hostIsAnimal = ParasiteRules.isAnimal(host);
        state.lostHostTicks = 0;
        remember(state, host);

        ParasiteHostData data = host.getData(ModAttachments.PARASITE_HOST);
        data.clear();
        data.owner = player.getUUID();
        data.stage = ParasiteStage.INITIAL;
        data.parasiteSeq = BeyonderData.getSequence(player);

        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1, player.getZ(), 6, 0.2, 0.4, 0.2, 0.01);
        level.playSound(null, player.blockPosition(), SoundEvents.SILVERFISH_STEP, SoundSource.PLAYERS, 1f, 0.5f);

        player.setGameMode(GameType.SPECTATOR);
        player.setCamera(host);
        bar(player, "ability.lotmcraft.parasitism.entered", COLOR, host.getDisplayName());
        sync(player);
    }

    private static void remember(ParasiteState state, Entity host) {
        state.lastX = host.getX();
        state.lastY = host.getY();
        state.lastZ = host.getZ();
        state.lastDim = host.level().dimension().location().toString();
    }

    public static void leaveHost(ServerPlayer player, @Nullable String reasonKey) {
        ParasiteState state = state(player);
        if (!state.isHidden()) return;

        LivingEntity host = findLiving(player.server, player.serverLevel(), state.hostId);
        ServerLevel targetLevel;
        Vec3 target;
        if (host != null && host.level() instanceof ServerLevel hostLevel) {
            targetLevel = hostLevel;
            target = safeSpot(hostLevel, host.position());
            releaseHostData(host, player.getUUID());
        } else {
            ServerLevel remembered = levelByName(player.server, state.lastDim);
            targetLevel = remembered != null ? remembered : player.serverLevel();
            target = safeSpot(targetLevel, new Vec3(state.lastX, state.lastY, state.lastZ));
        }

        GameType mode = restoreMode(state.savedGameMode);
        state.clearHidden();

        player.setCamera(player);
        player.setGameMode(mode);
        player.teleportTo(targetLevel, target.x, target.y, target.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0;
        targetLevel.playSound(null, player.blockPosition(), SoundEvents.SILVERFISH_STEP, SoundSource.PLAYERS, 1f, 0.7f);

        if (reasonKey != null) bar(player, reasonKey, COLOR);
        sync(player);
    }

    static void releaseHostData(LivingEntity host, UUID owner) {
        if (!host.hasData(ModAttachments.PARASITE_HOST)) return;
        ParasiteHostData data = host.getData(ModAttachments.PARASITE_HOST);
        if (!data.isMainBody() || !owner.equals(data.owner)) return;
        host.removeData(ModAttachments.PARASITE_HOST);
        host.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        DeceitHandler.onParasiteReleased(host);
    }

    public static void expel(ServerPlayer player, boolean destroyed) {
        if (!state(player).isHidden()) return;
        leaveHost(player, destroyed ? "ability.lotmcraft.parasitism.destroyed" : "ability.lotmcraft.parasitism.expelled");
        float damage = player.getMaxHealth() * (destroyed ? 0.6f : 0.25f);
        player.hurt(ModDamageTypes.source(player.level(), ModDamageTypes.SOUL_BASED), damage);
        SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT);
        sanity.increaseSanityAndSync(destroyed ? -0.15f : -0.05f, player);
        state(player).parasitizeReadyAt = player.serverLevel().getGameTime() + ParasiteRules.EJECT_COOLDOWN;
        sync(player);
    }

    public static void startTransformation(ServerPlayer player) {
        ParasiteState state = state(player);
        if (!state.isHidden()) {
            bar(player, "ability.lotmcraft.parasitism.not_inside", WARN_COLOR);
            return;
        }
        if (state.stage != ParasiteStage.INITIAL) {
            bar(player, "ability.lotmcraft.parasitism.already_deepening", WARN_COLOR);
            return;
        }
        LivingEntity host = getHost(player);
        if (host == null) return;

        state.stage = ParasiteStage.TRANSFORMING;
        state.transformTicks = ParasiteRules.TRANSFORM_TICKS;
        ParasiteHostData data = host.getData(ModAttachments.PARASITE_HOST);
        data.stage = ParasiteStage.TRANSFORMING;
        data.transformTicks = state.transformTicks;

        notifyTakeoverStart(host);
        bar(player, "ability.lotmcraft.parasitism.deepening", COLOR);
        sync(player);
    }

    static void notifyTakeoverStart(LivingEntity host) {
        host.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, false, true));
        host.level().playSound(null, host.blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.HOSTILE, 1f, 0.5f);
        if (host instanceof ServerPlayer hostPlayer) {
            AbilityUtil.sendActionBar(hostPlayer, Component.translatable("ability.lotmcraft.parasitism.host_warning").withStyle(ChatFormatting.DARK_RED));
        }
    }

    static int takeoverSecond(LivingEntity host, int parasiteSeq, int ticksLeft) {
        host.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
        if (host instanceof ServerPlayer hostPlayer && (ticksLeft / 20) % 5 == 0) {
            AbilityUtil.sendActionBar(hostPlayer, Component.translatable("ability.lotmcraft.parasitism.host_countdown", ticksLeft / 20)
                    .withColor(WARN_COLOR));
        }
        if (host.level() instanceof ServerLevel level && host.getRandom().nextInt(3) == 0) {
            level.sendParticles(ParticleTypes.SQUID_INK, host.getX(), host.getY() + host.getBbHeight() * 0.6, host.getZ(), 2, 0.15, 0.2, 0.15, 0.0);
        }

        int purge = purificationLevel(host, parasiteSeq);
        if (purge > 0) return purge;

        if (BeyonderData.isBeyonder(host) && RANDOM.nextFloat() < ParasiteRules.struggleChance(parasiteSeq, BeyonderData.getSequence(host))) {
            return 3;
        }
        return 0;
    }

    static int purificationLevel(LivingEntity host, int parasiteSeq) {
        if (!(host.level() instanceof ServerLevel level)) return 0;
        Location location = new Location(host.position(), level);
        for (String flag : PURIFYING_FLAGS) {
            if (parasiteSeq >= 1 && InteractionHandler.isInteractionPossible(location, flag, parasiteSeq - 1)) return 2;
        }
        for (String flag : PURIFYING_FLAGS) {
            if (InteractionHandler.isInteractionPossible(location, flag, parasiteSeq + 1)) return 1;
        }
        return 0;
    }

    private static void completeTransformation(ServerPlayer player, LivingEntity host) {
        ParasiteState state = state(player);
        if (!(host.level() instanceof ServerLevel hostLevel)) return;

        String shape = ShapeShiftingUtil.getEntityTypeString(host);
        String name = host.getName().getString();
        boolean beyonder = BeyonderData.isBeyonder(host);
        String pathway = beyonder ? BeyonderData.getPathway(host) : ParasiteState.NONE;
        int sequence = beyonder ? BeyonderData.getSequence(host) : ParasiteState.NO_SEQ;
        boolean animal = ParasiteRules.isAnimal(host);
        Vec3 pos = host.position();
        float yaw = host.getYRot();

        if (!consumeHost(host, player)) {
            leaveHost(player, "ability.lotmcraft.parasitism.host_survived");
            return;
        }

        GameType mode = restoreMode(state.savedGameMode);
        state.clearHidden();
        player.setCamera(player);
        player.setGameMode(mode);
        Vec3 spot = safeSpot(hostLevel, pos);
        player.teleportTo(hostLevel, spot.x, spot.y, spot.z, yaw, player.getXRot());
        player.fallDistance = 0;

        state.vessel = true;
        state.vesselShape = shape;
        state.vesselName = name;
        state.vesselPathway = pathway;
        state.vesselSeq = sequence;
        state.lifespan = 1f;
        state.vesselAnimal = animal;
        applyVesselShape(player, state);
        ParasiteAbilityAccess.refresh(player);

        hostLevel.playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.6f, 1.6f);
        bar(player, "ability.lotmcraft.parasitism.consumed", COLOR, name);
        sync(player);
    }

    static boolean consumeHost(LivingEntity host, LivingEntity parasite) {
        if (host.hasData(ModAttachments.PARASITE_HOST)) host.removeData(ModAttachments.PARASITE_HOST);
        String pathway = BeyonderData.isBeyonder(host) ? BeyonderData.getPathway(host) : ParasiteState.NONE;
        int sequence = BeyonderData.isBeyonder(host) ? BeyonderData.getSequence(host) : ParasiteState.NO_SEQ;
        CONSUMING.add(host.getUUID());
        boolean dead;
        try {
            dead = killBody(host, parasite);
        } finally {
            CONSUMING.remove(host.getUUID());
        }
        if (dead && host.level() instanceof ServerLevel level) AvatarManager.dropOwnCharacteristic(level, host, pathway, sequence);
        return dead;
    }

    static boolean killBody(LivingEntity body, @Nullable LivingEntity killer) {
        float lethal = Math.max(body.getMaxHealth(), body.getHealth() + body.getAbsorptionAmount()) * 100f;
        body.invulnerableTime = 0;
        body.hurt(ModDamageTypes.source(body.level(), ModDamageTypes.SOUL_BASED, killer), lethal);
        if (body.isAlive() && !body.isDeadOrDying()) body.kill();
        return !body.isAlive() || body.isDeadOrDying();
    }

    static void applyVesselShape(ServerPlayer player, ParasiteState state) {
        if (!state.vessel || state.vesselShape.isEmpty()) return;
        ShapeShiftingUtil.shapeShift(player, state.vesselShape, false);
        if (!state.vesselShape.startsWith("player:") && !state.vesselName.isEmpty()) {
            NameUtils.setPlayerName(player, state.vesselName);
        }
        state.vesselShapeApplied = true;
    }

    public static void abandonVessel(ServerPlayer player, boolean violent) {
        ParasiteState state = state(player);
        if (!state.vessel) return;
        state.clearVessel();
        if (!ControllingUtils.isControlling(player)) ShapeShiftingUtil.resetShape(player);
        ParasiteAbilityAccess.refresh(player);

        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1, player.getZ(), violent ? 30 : 12, 0.3, 0.6, 0.3, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.SILVERFISH_DEATH, SoundSource.PLAYERS, 1f, 0.5f);
        bar(player, violent ? "ability.lotmcraft.parasitism.vessel_died" : "ability.lotmcraft.parasitism.vessel_left", COLOR);
        sync(player);
    }

    public static void siphon(ServerPlayer player) {
        ParasiteState state = state(player);
        if (!state.vessel) {
            bar(player, "ability.lotmcraft.parasitism.no_vessel", WARN_COLOR);
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (now < state.siphonReadyAt) {
            bar(player, "ability.lotmcraft.parasitism.siphon_cooldown", WARN_COLOR, (state.siphonReadyAt - now + 19) / 20);
            return;
        }
        if (state.lifespan < ParasiteRules.SIPHON_COST - 0.001f) {
            bar(player, "ability.lotmcraft.parasitism.lifespan_empty", WARN_COLOR);
            return;
        }

        state.lifespan = Math.max(0f, state.lifespan - ParasiteRules.SIPHON_COST);
        state.siphonReadyAt = now + ParasiteRules.SIPHON_COOLDOWN;
        player.heal(player.getMaxHealth() * 0.35f);
        // the host's remaining years become the parasite's: its own age drops (Error can even bank negative years)
        float years = siphonYears(state);
        TwilightAging.setYears(player, TwilightAging.years(player) - years);
        if (BeyonderData.isBeyonder(player)) {
            BeyonderData.incrementSpirituality(player, BeyonderData.getMaxSpirituality(player) * 0.2f);
        }
        player.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(0.05f, player);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1f, 0.6f);
        bar(player, "ability.lotmcraft.parasitism.siphoned", COLOR, Math.round(years), Math.round(state.lifespan * 100));

        if (state.lifespan <= 0.001f) {
            abandonVessel(player, true);
            bar(player, "ability.lotmcraft.parasitism.vessel_withered", COLOR);
        } else {
            sync(player);
        }
    }

    static float siphonYears(ParasiteState state) {
        if (state.vesselAnimal) return 3f;
        float years = 15f;
        if (!ParasiteState.NONE.equals(state.vesselPathway) && state.vesselSeq <= 9) years += (10 - state.vesselSeq) * 5f;
        return years;
    }


    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ParasiteState state = state(player);
        if (state.isHidden()) tickHidden(player, state);
        if (state.isSpectating()) AvatarManager.tickSpectate(player, state);
        if (state.isControlling()) AvatarManager.tickControl(player, state);
        if (state.vessel) tickVessel(player, state);
    }

    private static void tickHidden(ServerPlayer player, ParasiteState state) {
        LivingEntity host = findLiving(player.server, player.serverLevel(), state.hostId);
        if (host == null || !host.isAlive()) {
            // a host that changes dimension is briefly missing; give it a few seconds before giving up
            if (++state.lostHostTicks > 60) leaveHost(player, "ability.lotmcraft.parasitism.host_lost");
            return;
        }
        state.lostHostTicks = 0;

        ParasiteHostData data = ParasiteApi.hostData(host);
        if (data == null || !data.isMainBody() || !player.getUUID().equals(data.owner)) {
            leaveHost(player, "ability.lotmcraft.parasitism.expelled");
            return;
        }

        if (host.level() != player.level() && host.level() instanceof ServerLevel hostLevel) {
            player.teleportTo(hostLevel, host.getX(), host.getY(), host.getZ(), player.getYRot(), player.getXRot());
        }
        if (!player.isSpectator()) player.setGameMode(GameType.SPECTATOR);
        if (player.getCamera() != host) player.setCamera(host);

        if (player.tickCount % 20 == 0) {
            remember(state, host);
            innerBodyBenefits(player, state.hostIsAnimal);
        }

        if (state.stage == ParasiteStage.TRANSFORMING) {
            state.transformTicks--;
            data.transformTicks = state.transformTicks;
            if (state.transformTicks % 20 == 0) {
                int result = takeoverSecond(host, BeyonderData.getSequence(player), state.transformTicks);
                if (result == 1 || result == 2) {
                    expel(player, result == 2);
                    return;
                }
                if (result == 3) {
                    leaveHost(player, "ability.lotmcraft.parasitism.host_fought_back");
                    state.parasitizeReadyAt = player.serverLevel().getGameTime() + ParasiteRules.EJECT_COOLDOWN;
                    return;
                }
                bar(player, "ability.lotmcraft.parasitism.progress", COLOR, Math.max(0, state.transformTicks / 20));
            }
            if (state.transformTicks <= 0) completeTransformation(player, host);
        }
    }

    private static void innerBodyBenefits(ServerPlayer player, boolean animal) {
        SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT);
        sanity.increaseSanityAndSync(animal ? -0.003f : 0.004f, player);
        if (player.getHealth() < player.getMaxHealth()) {
            player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + player.getMaxHealth() * 0.02f));
        }
    }

    private static void tickVessel(ServerPlayer player, ParasiteState state) {
        boolean wearing = !state.isHidden() && !state.isSpectating() && !ControllingUtils.isControlling(player);
        if (!wearing) return;
        // re-dress after control or anything else reset the shape; throttled so a bad shape never spams packets
        if (!state.vesselShapeApplied
                || (player.tickCount % 20 == 0 && player.getData(ModAttachments.SHAPE_SHIFT).getShape().isEmpty())) {
            applyVesselShape(player, state);
        }
        if (player.tickCount % 40 == 0) {
            SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT);
            sanity.increaseSanityAndSync(state.vesselAnimal ? -0.004f : 0.006f, player);
            if (player.getHealth() < player.getMaxHealth()) player.heal(player.getMaxHealth() * 0.01f);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        ParasiteState state = state(player);
        LivingEntity listener = null;
        if (state.isHidden()) {
            listener = getHost(player);
        } else if (state.isSpectating()) {
            listener = AvatarManager.hiddenListener(player, state);
            if (listener == null) return;
        } else {
            return;
        }

        event.setCanceled(true);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.parasitism.whisper_self", event.getMessage())
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        if (listener instanceof ServerPlayer hostPlayer) {
            AbilityUtil.sendActionBar(hostPlayer, Component.translatable("ability.lotmcraft.parasitism.whisper_host", event.getMessage())
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ParasiteState state = state(player);
        if (state.isHidden() || state.vessel) event.setAmount(event.getAmount() * 1.5f);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;

        if (entity instanceof ServerPlayer player) {
            ParasiteState state = state(player);
            if (state.vessel && !state.isHidden() && !state.isSpectating() && !ControllingUtils.isControlling(player)
                    && state.lifespan > 0.001f && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                // the borrowed body dies, the worms crawl out
                event.setCanceled(true);
                player.setHealth(Math.max(1f, player.getMaxHealth() * 0.3f));
                player.clearFire();
                abandonVessel(player, true);
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
                player.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(-0.05f, player);
                state.parasitizeReadyAt = level.getGameTime() + ParasiteRules.EJECT_COOLDOWN;
                sync(player);
                return;
            }
            onOwnerDied(player, state);
        }

        ParasiteHostData data = ParasiteApi.hostData(entity);
        if (data == null || CONSUMING.contains(entity.getUUID())) return;
        if (data.isMainBody()) {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(data.owner);
            entity.removeData(ModAttachments.PARASITE_HOST);
            if (owner != null && state(owner).isHidden() && entity.getUUID().equals(state(owner).hostId)) {
                leaveHost(owner, "ability.lotmcraft.parasitism.host_died");
            }
        } else {
            AvatarManager.onAvatarBodyDied(level, entity, data);
        }
    }

    private static void onOwnerDied(ServerPlayer player, ParasiteState state) {
        if (state.isHidden()) {
            LivingEntity host = getHost(player);
            if (host != null) releaseHostData(host, player.getUUID());
            player.setCamera(player);
            player.setGameMode(restoreMode(state.savedGameMode));
            state.clearHidden();
        }
        if (state.isSpectating()) AvatarManager.endSpectate(player, false);
        state.clearVessel();
        sync(player);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ParasiteState old = state(event.getOriginal());
        ParasiteState now = state(player);
        if (event.isWasDeath()) {
            now.copySettingsFrom(old);
        } else {
            now.read(old.write());
        }
        sync(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ParasiteState state = state(player);
        AvatarManager.onOwnerLogout(player, state);
        if (state.isHidden()) leaveHost(player, null);

        // a host logging out spits its parasite out
        ParasiteHostData data = ParasiteApi.hostData(player);
        if (data != null && data.isMainBody()) {
            ServerPlayer parasite = player.server.getPlayerList().getPlayer(data.owner);
            if (parasite != null && parasite != player) leaveHost(parasite, "ability.lotmcraft.parasitism.host_lost");
            else player.removeData(ModAttachments.PARASITE_HOST);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ParasiteState state = state(player);

        if (state.isHidden()) {
            player.setGameMode(restoreMode(state.savedGameMode));
            state.clearHidden();
            Vec3 spot = safeSpot(player.serverLevel(), player.position());
            player.teleportTo(spot.x, spot.y, spot.z);
        }
        if (state.isSpectating()) AvatarManager.endSpectate(player, false);
        if (state.isControlling() && !ControllingUtils.isControlling(player)) state.clearControl();
        state.vesselShapeApplied = false;

        ParasiteHostData data = ParasiteApi.hostData(player);
        if (data != null && data.isMainBody()) player.removeData(ModAttachments.PARASITE_HOST);

        AvatarManager.applyRefunds(player);
        ParasiteAbilityAccess.refresh(player);
        sync(player);
    }

    static void validateMainHost(LivingEntity host, ParasiteHostData data) {
        if (!(host.level() instanceof ServerLevel level)) return;
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(data.owner);
        if (owner != null && state(owner).isHidden() && host.getUUID().equals(state(owner).hostId)) return;
        host.removeData(ModAttachments.PARASITE_HOST);
        host.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
    }

}
