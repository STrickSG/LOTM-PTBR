package de.jakob.lotm.beyonders.abilities.darkness;

import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.bus.api.EventPriority;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Mob;
import de.jakob.lotm.util.mixin.TrackedEntityAccessor;
import de.jakob.lotm.util.mixin.ChunkMapAccessor;
import de.jakob.lotm.beyonders.abilities.darkness.handlers.NightmareWorld;
import de.jakob.lotm.beyonders.abilities.darkness.handlers.NightmareState;
import java.util.Arrays;
import de.jakob.lotm.attachments.ModAttachments;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.Clearable;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.world.InteractionResult;
import de.jakob.lotm.beyonders.abilities.moon.passives.MoonPassiveEvents;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.SealedDimensionData;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.combat.ReflectableShot;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.ControlBodyDouble;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.NightmareBodyEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncNightmareAbilityPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.data.NightmareCenter;
import de.jakob.lotm.util.helper.*;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import de.jakob.lotm.util.LotmText;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class NightmareAbility extends SelectableAbility {
    private static final HashMap<UUID, NightmareCenter> activeNightmaresServer = new HashMap<>();
    private static final HashMap<UUID, NightmareCenter> activeNightmaresClient = new HashMap<>();
    private static final HashSet<UUID> isReshaping = new HashSet<>();
    private static final HashMap<UUID, RegionSnapshot> storedRegions = new HashMap<>();
    private static final HashMap<ResourceKey<Level>, HashSet<BlockPos>> noDropPositions = new HashMap<>();
    private static final Map<UUID, Dream> dreams = new HashMap<>();
    private static final Set<UUID> ending = new HashSet<>();
    private static final int COPY_RADIUS = 25;
    private static final int SEQUENCE_SCALE = 5;
    private static final String RETURN_TAG = "lotm_nightmare_return";
    private static final String LAYER_TAG = "lotm_nightmare_layer";
    private static UUID loggingOut;

    public static HashMap<ResourceKey<Level>, HashSet<BlockPos>> getNoDropPositions() {
        return noDropPositions;
    }

    public NightmareAbility(String id) {
        super(id, 0.5f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        autoClear = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3000f, 2400f, 1900f, 900f, 600f, 400f, 250f, 100f));

        baseDamage = 17.2f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 40;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.nightmare.nightmare",
                //"ability.lotmcraft.nightmare.reshape",
                "ability.lotmcraft.nightmare.restrict",
                "ability.lotmcraft.nightmare.attack",
                "ability.lotmcraft.nightmare.teleport",
                "ability.lotmcraft.nightmare.state",
                "ability.lotmcraft.nightmare.world_create",
                "ability.lotmcraft.nightmare.world_enter",
                "ability.lotmcraft.nightmare.world_drag",
                "ability.lotmcraft.nightmare.world_release"};
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] names = getAllAbilityNames();
        return sequence <= 3 ? names : Arrays.copyOf(names, 5);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        switch(abilityIndex) {
            case 0 -> nightmare(level, entity);
            //case 1 -> reshape(level, entity);
            case 1 -> restrict(level, entity);
            case 2 -> attack(level, entity);
            case 3 -> teleport(level, entity);
            case 4 -> { if (entity instanceof ServerPlayer player) NightmareState.toggle(player); }
            case 5 -> { if (entity instanceof ServerPlayer player) NightmareWorld.create(player); }
            case 6 -> { if (entity instanceof ServerPlayer player) NightmareWorld.enter(player); }
            case 7 -> { if (entity instanceof ServerPlayer player) NightmareWorld.drag(player); }
            case 8 -> { if (entity instanceof ServerPlayer player) NightmareWorld.release(player); }
        }

        if(abilityIndex != 2){
            clearArtifactScaling(entity);
        }
    }

    private void teleport(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        if(!inNightmare(entity)) {
            if(entity instanceof ServerPlayer player) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatableWithFallback("lotmcraft.text.you_need_to_create_a_nightmare", "You need to create a Nightmare first.").withColor(0xFFff124d));
                player.connection.send(packet);
            }
            return;
        }

        Vec3 targetLoc = getTargetBlock(entity, 8).getCenter().add(0, 1, 0);
        if(!isBlockInRadius(targetLoc, entity.getUUID())) {
            if(entity instanceof ServerPlayer player) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatableWithFallback("lotmcraft.text.you_cant_teleport_outside_the_nightmare", "You cant teleport outside the nightmare.").withColor(0xFFff124d));
                player.connection.send(packet);
            }
            return;
        }
        level.playSound(null, targetLoc.x, targetLoc.y, targetLoc.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, .5f, 1);

        var validatedPos = TeleportationUtil.clampToBorder( (ServerLevel) level, targetLoc);

        entity.teleportTo(validatedPos.x, validatedPos.y, validatedPos.z);
        ParticleUtil.spawnParticles((ServerLevel) level, dustSmall, validatedPos.add(0, .5, 0), 30, .4, 1, .4, 0);
    }

    private void attack(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        if(!inNightmare(entity)) {
            if(entity instanceof ServerPlayer player) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatableWithFallback("lotmcraft.text.you_need_to_create_a_nightmare", "You need to create a Nightmare first.").withColor(0xFFff124d));
                player.connection.send(packet);
            }
            return;
        }

        Vec3 targetLoc = AbilityUtil.getTargetLocation(entity, baseDistance, 2);
        if(!isBlockInRadius(targetLoc, entity.getUUID())) {
            if(entity instanceof ServerPlayer player) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatableWithFallback("lotmcraft.text.you_cant_attack_outside_the_nightmare", "You cant attack outside the nightmare.").withColor(0xFFff124d));
                player.connection.send(packet);
            }
            return;
        }

        Vec3 startLoc = VectorUtil.getRelativePosition(targetLoc, entity.getLookAngle().normalize(), 0, random.nextDouble(-3, 3), random.nextDouble(1, 3));
        Vec3 dir = targetLoc.subtract(startLoc).normalize().scale(.6);

        AtomicReference<Vec3> currentPos = new AtomicReference<>(startLoc);

        AtomicBoolean hasHit = new AtomicBoolean(false);

        float damage = baseDamage;
        ReflectableShot shot = new ReflectableShot(entity, dir);
        ServerScheduler.scheduleUntil((ServerLevel) level, shot.during(() -> {
            Vec3 pos = currentPos.get();
            shot.tryReflect((ServerLevel) level, pos, 1.2);

            if(AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, 1.2f, ModDamageTypes.IMAGINATION, damage, pos, true, false, true, 0)) {
                hasHit.set(true);
                return;
            }
            BlockState state = level.getBlockState(BlockPos.containing(pos));
            if(!state.getCollisionShape(level, BlockPos.containing(pos)).isEmpty() || state.getBlock() == Blocks.VOID_AIR) {
                hasHit.set(true);
                return;
            }
            ParticleUtil.spawnParticles((ServerLevel) level, dustVerySmall, pos, 20, .25, 0);

            currentPos.set(pos.add(shot.direction()));
        }), () -> this.clearArtifactScaling(entity), hasHit);
    }

    private void restrict(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        if(!inNightmare(entity)) {
            if(entity instanceof ServerPlayer player) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatableWithFallback("lotmcraft.text.you_need_to_create_a_nightmare", "You need to create a Nightmare first.").withColor(0xFFff124d));
                player.connection.send(packet);
            }
            return;
        }

        LivingEntity targetEntity = AbilityUtil.getTargetEntity(entity, baseDistance, 2);
        if(targetEntity == null || !entity.getUUID().equals(dreamOf(targetEntity.getUUID()))) {
            Vec3 targetPos = AbilityUtil.getTargetLocation(entity, baseDistance, 1.5f, true);
            ParticleUtil.createParticleSpirals((ServerLevel) level, dustSmall, targetPos, 2, 2, 2.5, .5, 8, 20 * 5, 11, 8);
            return;
        }

        Location loc = new Location(targetEntity.position(), level);
        ParticleUtil.createParticleSpirals(dustVerySmall, loc, 1.2, 1.2, 2.5, .5, 8, 20 * 20, 11, 8);

        ServerScheduler.scheduleForDuration(0, 2, 20 * 2, () -> {
            if(entity.level().isClientSide)
                return;
            loc.setPosition(targetEntity.position());
            loc.setLevel(entity.level());
            Vec3 startPos = targetEntity.getEyePosition().subtract(0, .15, 0);

            ParticleUtil.drawParticleLine((ServerLevel) level, dustSmall, startPos, startPos.add(2.75, -3, 0), .25, 1);
            ParticleUtil.drawParticleLine((ServerLevel) level, dustSmall, startPos, startPos.add(-2.75, -3, 0), .25, 1);
            ParticleUtil.drawParticleLine((ServerLevel) level, dustSmall, startPos, startPos.add(0, -3, -2.75), .25, 1);
            ParticleUtil.drawParticleLine((ServerLevel) level, dustSmall, startPos, startPos.add(0, -3, 2.75), .25, 1);

            targetEntity.setOnGround(true);
            var pos = targetEntity.position();
            targetEntity.setDeltaMovement(new Vec3(0, 0, 0));
            targetEntity.hurtMarked = true;

            targetEntity.teleportTo(pos.x, pos.y, pos.z);
            targetEntity.hurtMarked = true;
            targetEntity.addEffect(new MobEffectInstance(ModEffects.ASLEEP, 20, 10, false, false, false));
        }, (ServerLevel) level);
    }

    private void reshape(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        if(isReshaping.contains(entity.getUUID())) {
            isReshaping.remove(entity.getUUID());
            return;
        }

        if(!inNightmare(entity)) {
            if(entity instanceof ServerPlayer player) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatableWithFallback("lotmcraft.text.you_need_to_create_a_nightmare", "You need to create a Nightmare first.").withColor(0xFFff124d));
                player.connection.send(packet);
            }
            return;
        }

        BlockPos targetLoc = AbilityUtil.getTargetBlock(entity, baseDistance, false);
        BlockState state = level.getBlockState(targetLoc);
        if(!isBlockInRadius(targetLoc.getCenter(), entity.getUUID()) || state.getCollisionShape(level, targetLoc).isEmpty()) {
            if(entity instanceof ServerPlayer player) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatableWithFallback("lotmcraft.text.select_a_solid_block_inside_the", "Select a solid block inside the nightmare.").withColor(0xFFff124d));
                player.connection.send(packet);
            }
            return;
        }

        isReshaping.add(entity.getUUID());

        double radius = entity.getEyePosition().distanceTo(targetLoc.getCenter());
        Block block = state.getBlock();

        AtomicBoolean shouldStop = new AtomicBoolean(false);

        ServerScheduler.scheduleUntil((ServerLevel) level, () -> {
            if(!activeNightmaresServer.containsKey(entity.getUUID())) {
                shouldStop.set(true);
                isReshaping.remove(entity.getUUID());
                return;
            }

            if(!isReshaping.contains(entity.getUUID())) {
                shouldStop.set(true);
                return;
            }

            BlockPos currentTarget = AbilityUtil.getTargetBlock(entity, radius - 2, radius, false);

            if(currentTarget.getCenter().distanceTo(entity.position()) < 5)
                return;

            createBlockSphere(block, (ServerLevel) level, currentTarget.getCenter(), entity.getUUID());
        }, 2, null, shouldStop);

    }

    public static boolean isDreaming(LivingEntity entity) {
        return dreamOf(entity.getUUID()) != null;
    }

    public static void stopNightmare(UUID uuid) {
        stopNightmare(uuid, null, null, 0f);
    }

    public static boolean dispelFor(net.minecraft.world.entity.LivingEntity entity) {
        for (Map.Entry<UUID, Dream> e : new ArrayList<>(dreams.entrySet())) {
            Dream dream = e.getValue();
            if (e.getKey().equals(entity.getUUID()) || e.getKey().equals(dreamOf(entity.getUUID()))
                    || (dream.level() == entity.level() && entity.position().distanceToSqr(dream.center()) <= dream.radius() * (double) dream.radius())) {
                stopNightmare(e.getKey());
                return true;
            }
        }
        return false;
    }

    private static boolean stopNightmare(UUID uuid, UUID owner, DamageSource source, float amount) {
        if (!ending.add(uuid)) return false;
        try {
            Dream dream = dreams.remove(uuid);
            activeNightmaresServer.remove(uuid);
            storedRegions.remove(uuid);
            if (dream == null) return false;
            MinecraftServer server = dream.level.getServer();
            boolean hit = false;
            if (server != null && owner != null && source != null && amount > 0) {
                LivingEntity entity = find(server, owner);
                if (entity != null && entity.isAlive()) {
                    entity.invulnerableTime = 0;
                    hit = entity.hurt(source, amount);
                }
            }
            restore(dream);
            dream.level.getEntitiesOfClass(ItemEntity.class, new AABB(BlockPos.containing(dream.center)).inflate(dream.radius + 32),
                    item -> uuid.equals(layer(item))).forEach(Entity::discard);
            dream.level.getEntitiesOfClass(Entity.class, new AABB(BlockPos.containing(dream.center)).inflate(dream.radius + 64),
                    e -> !(e instanceof LivingEntity) && e.getPersistentData().hasUUID(LAYER_TAG)
                            && uuid.equals(e.getPersistentData().getUUID(LAYER_TAG))).forEach(e -> {
                if (e instanceof net.minecraft.world.Container container) container.clearContent();
                e.discard();
            });
            sendBack(server, uuid, dream.casterSpot);
            discard(server, dream.casterBody);
            for (Target target : dream.targets) {
                sendBack(server, target.id, target.spot);
                discard(server, target.body);
            }
            refresh(uuid, dream);
            syncFog(server, uuid, false, Vec3.ZERO, 0);
            return hit;
        } finally {
            ending.remove(uuid);
        }
    }

    public BlockPos getTargetBlock(LivingEntity entity, double radius) {
        Vec3 lookDirection = entity.getLookAngle().normalize();
        Vec3 playerPosition = entity.position().add(0, entity.getEyeHeight(), 0);

        Vec3 targetPosition = playerPosition;

        for(int i = 0; i < radius; i++) {
            targetPosition = playerPosition.add(lookDirection.scale(i));

            BlockState block = entity.level().getBlockState(BlockPos.containing(targetPosition));

            if (!block.getCollisionShape(entity.level(), BlockPos.containing(targetPosition)).isEmpty()) {
                targetPosition = playerPosition.add(lookDirection.scale(i - 1));
            }
        }

        return BlockPos.containing(targetPosition);
    }

    private final DustParticleOptions dustSmall = new DustParticleOptions(new Vector3f(250 / 255f, 40 / 255f, 64 / 255f), 1.2f);
    private final DustParticleOptions dustVerySmall = new DustParticleOptions(new Vector3f(250 / 255f, 40 / 255f, 64 / 255f), .7f);

    private void nightmare(Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer caster)) return;

        if (activeNightmaresServer.containsKey(caster.getUUID())) {
            stopNightmare(caster.getUUID());
            return;
        }

        MinecraftServer server = caster.getServer();
        if (server == null) return;
        int playerSeq = BeyonderData.getSequence(caster);
        List<UUID> same = new ArrayList<>();
        for (Map.Entry<UUID, Dream> entry : dreams.entrySet()) {
            LivingEntity other = find(server, entry.getKey());
            int otherSeq = other == null ? entry.getValue().casterSeq : BeyonderData.getSequence(other);
            if (otherSeq == playerSeq) same.add(entry.getKey());
        }
        if (!same.isEmpty()) {
            bar(caster, Component.translatableWithFallback("lotmcraft.text.both_nightmares_are_broken", "Both nightmares are broken."));
            for (UUID id : same) {
                LivingEntity other = find(server, id);
                if (other instanceof ServerPlayer player && player != caster) bar(player, Component.translatableWithFallback("lotmcraft.text.both_nightmares_are_broken", "Both nightmares are broken."));
                stopNightmare(id);
            }
            return;
        }
        if (dreamOf(caster.getUUID()) != null) {
            bar(caster, Component.translatableWithFallback("lotmcraft.text.you_are_already_dreaming", "You are already dreaming."));
            return;
        }
        if (BeyonderData.getSequence(caster) >= 7 && !NightmareState.isActive(caster)) {
            bar(caster, Component.translatableWithFallback("lotmcraft.msg.nightmare_ability.you_must_enter_the_nightmare_state", "You must enter the Nightmare State first."));
            return;
        }

        int seq = AbilityUtil.getSeqWithArt(caster, this);
        int reach = COPY_RADIUS + SEQUENCE_SCALE * Math.max(0, 7 - seq);
        List<LivingEntity> pool = new ArrayList<>();
        if (seq <= 4) {
            pool.addAll(AbilityUtil.getNearbyEntities(caster, (ServerLevel) caster.level(), caster.position(), reach, false, true));
        } else {
            LivingEntity looked = AbilityUtil.getTargetEntity(caster, reach, 2);
            if (looked != null && looked != caster) pool.add(looked);
        }
        pool.removeIf(candidate -> candidate instanceof NightmareBodyEntity || candidate instanceof ControlBodyDouble
                || candidate.hasEffect(ModEffects.ANTI_DREAMING));
        for (LivingEntity candidate : pool) MoonPassiveEvents.onDraggedIntoNightmare(caster, candidate);
        if (pool.isEmpty()) {
            bar(caster, Component.translatableWithFallback("lotmcraft.text.no_target_in_sight", "No target in sight."));
            return;
        }

        float casterSpirit = BeyonderData.getSpirituality(caster);
        boolean dreaming = false;
        boolean tooStrong = false;
        List<LivingEntity> pulled = new ArrayList<>();
        float strongest = 0;
        for (LivingEntity candidate : pool) {
            if (dreamOf(candidate.getUUID()) != null) {
                dreaming = true;
                continue;
            }
            float spirit = BeyonderData.getSpirituality(candidate);
            if (spirit > casterSpirit) {
                tooStrong = true;
                continue;
            }
            strongest = Math.max(strongest, spirit);
            pulled.add(candidate);
        }
        if (pulled.isEmpty()) {
            bar(caster, (tooStrong ? Component.translatableWithFallback("lotmcraft.text.their_spirituality_is_too_high", "Their spirituality is too high.") : (dreaming ? Component.translatableWithFallback("lotmcraft.text.they_are_already_dreaming", "They are already dreaming.") : Component.translatableWithFallback("lotmcraft.text.no_target_in_sight", "No target in sight."))));
            return;
        }

        ServerLevel source = (ServerLevel) caster.level();
        Vec3 centerPos = caster.position();
        int seconds = (int) Math.min(60f, 8 + (casterSpirit - strongest) / 150f);

        NightmareState.Home home = NightmareState.release(caster);
        Spot casterSpot = home == null ? spot(caster)
                : new Spot(home.dimension(), home.position().x, home.position().y, home.position().z, home.yRot(), home.xRot());
        remember(caster);
        if (home != null) {
            CompoundTag remembered = caster.getPersistentData().getCompound(RETURN_TAG);
            remembered.putDouble("x", casterSpot.x);
            remembered.putDouble("y", casterSpot.y);
            remembered.putDouble("z", casterSpot.z);
            remembered.putFloat("yrot", casterSpot.yRot);
            remembered.putFloat("xrot", casterSpot.xRot);
        }
        UUID casterBody = leaveBody(caster, caster.getUUID(), new Vec3(casterSpot.x, casterSpot.y, casterSpot.z), casterSpot.yRot, casterSpot.xRot);

        List<Target> targets = new ArrayList<>();
        for (LivingEntity target : pulled) {
            if (target instanceof ServerPlayer targetPlayer) remember(targetPlayer);
            UUID body = leaveBody(target, caster.getUUID());
            targets.add(new Target(target.getUUID(), spot(target), body));
        }

        UUID casterId = caster.getUUID();
        Dream created = new Dream(source, casterSpot, centerPos, casterBody, targets, seq, reach, new LinkedHashMap<>(), new HashMap<>());
        dreams.put(casterId, created);
        activeNightmaresServer.put(casterId, new NightmareCenter(source, centerPos, reach * reach));
        refresh(casterId, created);
        for (Mob mob : source.getEntitiesOfClass(Mob.class, new AABB(BlockPos.containing(centerPos)).inflate(reach + 16),
                mob -> mob.getTarget() != null && !Objects.equals(layer(mob), layer(mob.getTarget())))) {
            mob.setTarget(null);
        }
        syncFog(server, casterId, true, centerPos, reach);

        int[] remaining = {seconds * 20};
        AtomicBoolean shouldStop = new AtomicBoolean(false);
        ServerScheduler.scheduleUntil(source, () -> {
            Dream dream = dreams.get(casterId);
            if (dream != created) {
                shouldStop.set(true);
                return;
            }
            if (escaped(dream, casterId, true)) {
                shouldStop.set(true);
                stopNightmare(casterId);
                return;
            }
            for (Target target : dream.targets) {
                if (escaped(dream, target.id, false)) {
                    shouldStop.set(true);
                    stopNightmare(casterId);
                    return;
                }
            }
            if (--remaining[0] <= 0) {
                shouldStop.set(true);
                stopNightmare(casterId);
            }
        }, 1, null, shouldStop);
    }

    // These pick the map by logical side (the entity's level). FMLEnvironment.dist is the physical side,
    // which is CLIENT in singleplayer, so the integrated server used to read the client map.
    public static boolean hasActiveNightmare(LivingEntity entity) {
        if(entity.level().isClientSide)
            return activeNightmaresClient.containsKey(entity.getUUID());
        return activeNightmaresServer.containsKey(entity.getUUID());
    }

    public static boolean isAffectedByNightmare(LivingEntity entity) {
        if(entity.level().isClientSide) {
            for(Map.Entry<UUID, NightmareCenter> entry : activeNightmaresClient.entrySet()) {
                if(entity.getUUID().equals(entry.getKey()))
                    continue;
                if(entity.level() != entry.getValue().level())
                    continue;

                if(entity.position().distanceToSqr(entry.getValue().pos()) <= entry.getValue().radiusSquared())
                    return true;
            }

        }
        else {
            for(Map.Entry<UUID, NightmareCenter> entry : activeNightmaresServer.entrySet()) {
                if(entity.getUUID().equals(entry.getKey()))
                    continue;
                if(entity.level() != entry.getValue().level())
                    continue;

                if(entity.position().distanceToSqr(entry.getValue().pos()) <= entry.getValue().radiusSquared())
                    return true;
            }

        }
        return false;
    }

    private boolean isBlockInRadius(Vec3 pos, UUID casterUUID) {
        if(!activeNightmaresServer.containsKey(casterUUID))
            return false;

        NightmareCenter center = activeNightmaresServer.get(casterUUID);
        return pos.distanceToSqr(center.pos()) <= center.radiusSquared();
    }

    private void createBlockSphere(Block block, ServerLevel level, Vec3 center, UUID casterUuid) {
        int radius = 3;
        BlockPos centerPos = BlockPos.containing(center);

        // Capture the sphere BEFORE modifying it so we can restore it later
        if (storedRegions.containsKey(casterUuid)) {
            storedRegions.get(casterUuid).captureSphere(level, centerPos, radius);
        }

        // Iterate through all positions in a cube around the center
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    // Calculate distance from center
                    double distance = Math.sqrt(x * x + y * y + z * z);

                    // Only place blocks within the sphere radius
                    if (distance <= radius) {
                        BlockPos pos = centerPos.offset(x, y, z);
                        BlockState currentState = level.getBlockState(pos);

                        // Only replace passable blocks (air, water, lava, etc.)
                        if (currentState.getCollisionShape(level, pos).isEmpty() && isBlockInRadius(pos.getCenter(), casterUuid)) {
                            level.setBlock(pos, block.defaultBlockState(), 3);
                            markNoDrop(level, pos);
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        BlockPos pos = event.getPos();
        ResourceKey<Level> dimension = event.getLevel().dimension();

        if (isNoDropMarked(dimension, pos)) {
            event.getDrops().clear();
            unmarkNoDrop((ServerLevel) event.getLevel(), pos);
        }
    }

    private static void markNoDrop(ServerLevel level, BlockPos pos) {
        noDropPositions.computeIfAbsent(level.dimension(), k -> new HashSet<>()).add(pos.immutable());
    }

    private static void unmarkNoDrop(ServerLevel level, BlockPos pos) {
        HashSet<BlockPos> set = noDropPositions.get(level.dimension());
        if (set != null) set.remove(pos);
    }

    private static boolean isNoDropMarked(ResourceKey<Level> dimension, BlockPos pos) {
        HashSet<BlockPos> set = noDropPositions.get(dimension);
        return set != null && set.contains(pos);
    }

    @OnlyIn(Dist.CLIENT)
    public static void syncToClient(UUID uuid, double x, double y, double z, double radius, boolean active) {
        if(FMLEnvironment.dist != Dist.CLIENT)
            return;

        if(!active) {
            activeNightmaresClient.remove(uuid);
            return;
        }

        NightmareCenter center = new NightmareCenter(Minecraft.getInstance().level, new Vec3(x, y, z), radius * radius);
        activeNightmaresClient.put(uuid, center);
    }

    private static boolean inNightmare(LivingEntity entity) {
        NightmareCenter center = activeNightmaresServer.get(entity.getUUID());
        return center != null && entity.level() == center.level();
    }

    private static UUID dreamOf(UUID id) {
        if (dreams.containsKey(id)) return id;
        for (Map.Entry<UUID, Dream> entry : dreams.entrySet()) {
            for (Target target : entry.getValue().targets) {
                if (target.id.equals(id)) return entry.getKey();
            }
        }
        return null;
    }

    private static void syncFog(MinecraftServer server, UUID casterId, boolean active, Vec3 center, int radius) {
        if (server == null) return;
        ServerPlayer caster = server.getPlayerList().getPlayer(casterId);
        if (caster != null) PacketHandler.sendToPlayer(caster, new SyncNightmareAbilityPacket(center.x, center.y, center.z, active ? radius : 0, active));
    }

    public static UUID layer(Entity entity) {
        if (dreams.isEmpty() || entity == null) return null;
        if (entity instanceof ItemEntity item) {
            CompoundTag data = item.getPersistentData();
            return data.hasUUID(LAYER_TAG) ? data.getUUID(LAYER_TAG) : null;
        }
        return dreamOf(entity.getUUID());
    }

    public static boolean hiddenFrom(Entity entity, ServerPlayer viewer) {
        if (dreams.isEmpty()) return false;
        UUID own = layer(entity);
        UUID seen = layer(viewer);
        if (Objects.equals(own, seen)) return false;
        if (own != null) return true;
        return entity instanceof Player || entity instanceof NightmareBodyEntity;
    }

    private static void refresh(UUID casterId, Dream dream) {
        Set<UUID> ids = new HashSet<>();
        ids.add(casterId);
        for (Target target : dream.targets) ids.add(target.id);
        List<ServerPlayer> viewers = new ArrayList<>();
        for (UUID id : ids) if (dream.level.getEntity(id) instanceof ServerPlayer player) viewers.add(player);
        List<ServerPlayer> everyone = dream.level.players();
        for (Object tracked : List.copyOf(((ChunkMapAccessor) dream.level.getChunkSource().chunkMap).lotm$entityMap().values())) {
            TrackedEntityAccessor accessor = (TrackedEntityAccessor) tracked;
            Entity entity = accessor.lotm$entity();
            if (ids.contains(entity.getUUID()) || entity instanceof ItemEntity) accessor.lotm$updatePlayers(everyone);
            else if (!viewers.isEmpty()) accessor.lotm$updatePlayers(viewers);
        }
    }

    private static void capture(Dream dream, BlockPos pos) {
        BlockPos key = pos.immutable();
        if (dream.states.containsKey(key) || !dream.level.isLoaded(key)) return;
        dream.states.put(key, dream.level.getBlockState(key));
        BlockEntity blockEntity = dream.level.getBlockEntity(key);
        if (blockEntity != null) dream.entities.put(key, blockEntity.saveWithFullMetadata(dream.level.registryAccess()));
    }

    private static void captureAround(Dream dream, BlockPos pos) {
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) capture(dream, pos.offset(x, y, z));
            }
        }
    }

    private static void restore(Dream dream) {
        ServerLevel level = dream.level;
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
        dream.states.forEach((pos, state) -> {
            if (level.getBlockState(pos) == state) return;
            Clearable.tryClear(level.getBlockEntity(pos));
            level.setBlock(pos, state, flags);
        });
        dream.entities.forEach((pos, tag) -> {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity == null) return;
            blockEntity.loadWithComponents(tag, level.registryAccess());
            blockEntity.setChanged();
            BlockState state = level.getBlockState(pos);
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        });
    }

    private static Dream dreamFor(Entity entity) {
        if (dreams.isEmpty() || entity == null || entity.level().isClientSide) return null;
        UUID session = dreamOf(entity.getUUID());
        return session == null ? null : dreams.get(session);
    }

    @SubscribeEvent
    public static void onDreamBreak(BlockEvent.BreakEvent event) {
        Dream dream = dreamFor(event.getPlayer());
        if (dream != null) captureAround(dream, event.getPos());
    }

    @SubscribeEvent
    public static void onDreamInteract(PlayerInteractEvent.RightClickBlock event) {
        Dream dream = dreamFor(event.getEntity());
        if (dream == null) return;
        captureAround(dream, event.getPos());
        if (event.getFace() != null) captureAround(dream, event.getPos().relative(event.getFace()));
    }

    @SubscribeEvent
    public static void onDreamItem(PlayerInteractEvent.RightClickItem event) {
        Dream dream = dreamFor(event.getEntity());
        if (dream == null) return;
        if (event.getEntity().pick(event.getEntity().blockInteractionRange(), 0, true) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            captureAround(dream, hit.getBlockPos());
            captureAround(dream, hit.getBlockPos().relative(hit.getDirection()));
        }
    }

    @SubscribeEvent
    public static void onDreamDrops(BlockDropsEvent event) {
        if (dreams.isEmpty() || event.getBreaker() == null) return;
        UUID session = dreamOf(event.getBreaker().getUUID());
        if (session == null) return;
        for (ItemEntity item : event.getDrops()) item.getPersistentData().putUUID(LAYER_TAG, session);
        event.setDroppedExperience(0);
    }

    @SubscribeEvent
    public static void onDreamEntitySpawn(EntityJoinLevelEvent event) {
        if (dreams.isEmpty() || event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)) return;
        Entity entity = event.getEntity();
        if (entity instanceof LivingEntity || entity instanceof ItemEntity || entity.getPersistentData().hasUUID(LAYER_TAG)) return;
        for (Map.Entry<UUID, Dream> e : dreams.entrySet()) {
            Dream dream = e.getValue();
            if (dream.level != level) continue;
            if (entity.position().distanceToSqr(dream.center) > (dream.radius + 8.0) * (dream.radius + 8.0)) continue;
            entity.getPersistentData().putUUID(LAYER_TAG, e.getKey());
            return;
        }
    }

    @SubscribeEvent
    public static void onDreamToss(ItemTossEvent event) {
        if (dreams.isEmpty() || event.getPlayer().level().isClientSide) return;
        UUID session = dreamOf(event.getPlayer().getUUID());
        if (session != null) event.getEntity().getPersistentData().putUUID(LAYER_TAG, session);
    }

    @SubscribeEvent
    public static void onDreamPickup(ItemEntityPickupEvent.Pre event) {
        if (dreams.isEmpty() || event.getPlayer().level().isClientSide) return;
        if (!Objects.equals(layer(event.getItemEntity()), layer(event.getPlayer()))) event.setCanPickup(TriState.FALSE);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCrossDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (dreams.isEmpty() || victim.level().isClientSide || victim instanceof NightmareBodyEntity) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker == null || attacker == victim) return;
        if (!Objects.equals(layer(attacker), layer(victim))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDreamTarget(LivingChangeTargetEvent event) {
        if (dreams.isEmpty() || event.getEntity().level().isClientSide) return;
        LivingEntity next = event.getNewAboutToBeSetTarget();
        if (next != null && !Objects.equals(layer(next), layer(event.getEntity()))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDreamTravel(EntityTravelToDimensionEvent event) {
        if (dreamFor(event.getEntity()) != null) event.setCanceled(true);
    }

    public static boolean occupies(ServerLevel level) {
        for (Dream dream : dreams.values()) {
            if (dream.level == level && level.dimension() == ModDimensions.DREAM_MAZE_DIMENSION_KEY) return true;
        }
        return false;
    }

    public static boolean strikeBody(UUID session, UUID owner, DamageSource source, float amount) {
        if (owner == null || amount <= 0 || !dreams.containsKey(session)) return false;
        return stopNightmare(session, owner, source, amount);
    }

    private static boolean escaped(Dream dream, UUID id, boolean caster) {
        LivingEntity entity = find(dream.level.getServer(), id);
        if (entity == null) return false;
        if (!entity.isAlive() || entity.isRemoved()) return caster;
        if (entity.level() != dream.level) return true;
        double distance = entity.position().distanceTo(dream.center);
        if (distance <= dream.radius - 2) return false;
        if (distance > dream.radius && entity instanceof ServerPlayer && BeyonderData.getSequence(entity) <= dream.casterSeq - 1) return true;
        Vec3 offset = entity.position().subtract(dream.center);
        if (offset.lengthSqr() < 1.0E-4) return false;
        Vec3 inward = offset.normalize().reverse();
        if (distance > dream.radius + 4) {
            place(entity, dream.level, stand(dream.level, dream.center.subtract(inward.scale(dream.radius - 2))), entity.getYRot(), entity.getXRot());
            return false;
        }
        Vec3 motion = entity.getDeltaMovement();
        double outward = -motion.dot(inward);
        if (outward > 0) motion = motion.add(inward.scale(outward));
        entity.setDeltaMovement(motion.add(inward.scale(0.08)));
        entity.hurtMarked = true;
        return false;
    }

    private static void bar(ServerPlayer player, net.minecraft.network.chat.MutableComponent text) {
        player.connection.send(new ClientboundSetActionBarTextPacket(text.withColor(0xFFff124d)));
    }

    private static Spot spot(LivingEntity entity) {
        return new Spot(entity.level().dimension(), entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
    }

    private static void remember(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dim", player.level().dimension().location().toString());
        tag.putDouble("x", player.getX());
        tag.putDouble("y", player.getY());
        tag.putDouble("z", player.getZ());
        tag.putFloat("yrot", player.getYRot());
        tag.putFloat("xrot", player.getXRot());
        ListTag items = new ListTag();
        player.getInventory().save(items);
        tag.put("items", items);
        tag.putInt("selected", player.getInventory().selected);
        ItemStack carried = player.containerMenu.getCarried();
        if (!carried.isEmpty()) {
            CompoundTag carriedTag = new CompoundTag();
            carried.save(player.registryAccess(), carriedTag);
            tag.put("carried", carriedTag);
        }
        tag.put("ender", player.getEnderChestInventory().createTag(player.registryAccess()));
        player.getPersistentData().put(RETURN_TAG, tag);
    }

    private static void restoreInventory(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData().getCompound(RETURN_TAG);
        if (!tag.contains("items")) return;
        player.getInventory().load(tag.getList("items", 10));
        player.getInventory().selected = tag.getInt("selected");
        if (tag.contains("ender")) player.getEnderChestInventory().fromTag(tag.getList("ender", 10), player.registryAccess());
        ItemStack carried = tag.contains("carried")
                ? ItemStack.parse(player.registryAccess(), tag.getCompound("carried")).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
        player.containerMenu.setCarried(carried);
        player.connection.send(new ClientboundSetCarriedItemPacket(player.getInventory().selected));
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
    }

    private static UUID leaveBody(LivingEntity entity, UUID session) {
        return leaveBody(entity, session, entity.position(), entity.getYRot(), entity.getXRot());
    }

    private static UUID leaveBody(LivingEntity entity, UUID session, Vec3 at, float yRot, float xRot) {
        NightmareBodyEntity body = new NightmareBodyEntity(ModEntities.NIGHTMARE_BODY.get(), entity.level());
        body.moveTo(at.x, at.y, at.z, yRot, xRot);
        body.yBodyRot = entity.yBodyRot;
        body.yHeadRot = entity.yHeadRot;
        body.setSession(session);
        body.setOwner(entity.getUUID());
        if (entity instanceof ServerPlayer player) body.setSkin(player.getUUID());
        entity.level().addFreshEntity(body);
        body.holdChunk();
        return body.getUUID();
    }

    private static Vec3 stand(ServerLevel level, Vec3 preferred) {
        BlockPos pos = BlockPos.containing(preferred);
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos feet = pos.above(dy);
            if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
                return dy == 0 ? preferred : new Vec3(preferred.x, feet.getY(), preferred.z);
            }
        }
        return preferred;
    }

    private static LivingEntity place(LivingEntity entity, ServerLevel level, Vec3 pos, float yRot, float xRot) {
        if (entity instanceof ServerPlayer player) {
            player.teleportTo(level, pos.x, pos.y, pos.z, yRot, xRot);
            return player;
        }
        entity.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), yRot, xRot);
        return entity;
    }

    private static void sendBack(MinecraftServer server, UUID id, Spot spot) {
        LivingEntity entity = find(server, id);
        if (entity == null) return;
        ServerLevel level = server.getLevel(spot.dimension);
        if (level == null) return;
        if (entity instanceof ServerPlayer player) NightmareState.release(player);
        place(entity, level, new Vec3(spot.x, spot.y, spot.z), spot.yRot, spot.xRot);
        if (entity instanceof ServerPlayer player) {
            restoreInventory(player);
            if (!player.getUUID().equals(loggingOut) && player.level().dimension().equals(spot.dimension)) {
                player.getPersistentData().remove(RETURN_TAG);
            }
        }
        level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.5f, 0.6f);
    }

    private static void discard(MinecraftServer server, UUID id) {
        Entity entity = find(server, id);
        if (entity != null) entity.discard();
    }

    private static LivingEntity find(MinecraftServer server, UUID id) {
        if (server == null) return null;
        LivingEntity gone = null;
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (!(entity instanceof LivingEntity living)) continue;
            if (!living.isRemoved() && living.isAlive()) return living;
            if (gone == null) gone = living;
        }
        return gone;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        loggingOut = event.getEntity().getUUID();
        try {
            UUID caster = dreamOf(loggingOut);
            if (caster != null) stopNightmare(caster);
        } finally {
            loggingOut = null;
        }
    }

    private static boolean blockedConsumable(LivingEntity entity, ItemStack stack) {
        if (!(entity instanceof ServerPlayer player) || dreamOf(player.getUUID()) == null) return false;
        if (!(stack.getItem() instanceof BeyonderPotion) && !(stack.getItem() instanceof BeyonderCharacteristicItem)) return false;
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.nightmare.no_consume").withColor(0x6d32a8));
        return true;
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (!blockedConsumable(event.getEntity(), event.getItemStack())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    @SubscribeEvent
    public static void onStartUsing(LivingEntityUseItemEvent.Start event) {
        if (blockedConsumable(event.getEntity(), event.getItem())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        if (!data.contains(RETURN_TAG) || dreamOf(player.getUUID()) != null) return;
        CompoundTag tag = data.getCompound(RETURN_TAG);
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("dim")));
        MinecraftServer server = player.getServer();
        ServerLevel destination = server == null ? null : server.getLevel(dimension);
        if (destination != null) {
            player.teleportTo(destination, tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"), tag.getFloat("yrot"), tag.getFloat("xrot"));
        }
        restoreInventory(player);
        data.remove(RETURN_TAG);
    }

    @SubscribeEvent
    public static void onDreamDeath(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || hasActiveNightmare(entity)) return;
        UUID caster = dreamOf(entity.getUUID());
        if (caster == null || event.getAmount() < entity.getHealth()) return;
        event.setCanceled(true);
        MinecraftServer server = entity.getServer();
        UUID id = entity.getUUID();
        DamageSource source = event.getSource();
        stopNightmare(caster);
        LivingEntity woken = find(server, id);
        if (woken == null || !woken.isAlive()) return;
        woken.invulnerableTime = 0;
        woken.hurt(source, Float.MAX_VALUE);
        if (woken.isAlive()) woken.kill();
    }

    private record Spot(ResourceKey<Level> dimension, double x, double y, double z, float yRot, float xRot) {}

    public static List<LivingEntity> dreamers(LivingEntity caster) {
        Dream dream = dreams.get(caster.getUUID());
        List<LivingEntity> found = new ArrayList<>();
        if (dream == null) return found;
        for (Target target : dream.targets) {
            if (dream.level.getEntity(target.id) instanceof LivingEntity living && living.isAlive()) found.add(living);
        }
        return found;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (dreams.isEmpty() || event.getServer().getTickCount() % 20 != 0) return;
        for (Dream dream : dreams.values()) {
            if (dream.casterSeq > 3) continue;
            for (Target target : dream.targets) {
                if (!(dream.level.getEntity(target.id) instanceof LivingEntity living) || !living.isAlive()) continue;
                living.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityWithSequenceDifference(0.01f * (4 - dream.casterSeq), living, BeyonderData.getSequence(living), dream.casterSeq);
            }
        }
    }

    private record Target(UUID id, Spot spot, UUID body) {}

    private record Dream(ServerLevel level, Spot casterSpot, Vec3 center, UUID casterBody, List<Target> targets, int casterSeq, int radius, Map<BlockPos, BlockState> states, Map<BlockPos, CompoundTag> entities) {}

}