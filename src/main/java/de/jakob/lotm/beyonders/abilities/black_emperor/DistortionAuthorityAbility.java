package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthorityHandler;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DistortionAuthorityAbility extends SelectableAbility {

    private static final double FIELD_RADIUS = 14.0;
    private static final int FIELD_DURATION = 20 * 12;
    private static final int FIELD_INTERVAL = 5;
    private static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mausoleum"));

    private static final long TARGET_DURATION = 20L * 20L;
    private static final long NO_TIMEOUT = -1L;

    private static final int INNER = 10;
    private static final int FLOOR_Y = 63;
    private static final int WALL_HEIGHT = 3;
    private static final int SLOT_SPACING = 32;
    private static final int SLOTS_PER_ROW = 8;
    private static final int CHECK_INTERVAL = 10;

    private static final float SANITY_PER_CHECK = 0.01f;
    private static final float SPIRITUALITY_PER_CHECK = 0.01f;
    private static final int ESCAPE_TICKS = 20;

    private static final Set<String> SEAL_PATHWAYS = Set.of("black_emperor", "door", "darkness");

    private record ReturnPoint(ResourceKey<Level> dimension, Vec3 pos) {}

    private record Space(UUID owner, UUID occupant, int occupantId, boolean selfCast,
                         ResourceKey<Level> returnDimension, Vec3 returnPos,
                         ServerLevel level, BlockPos min, AABB interior, AABB shell,
                         long until, List<BlockPos> placed) {

        boolean expired(long now) {
            return until >= 0 && now >= until;
        }
    }

    private static final List<Space> SPACES = new ArrayList<>();
    private static final Map<UUID, ReturnPoint> PENDING_RETURNS = new HashMap<>();
    private static final Map<UUID, Integer> ESCAPE_PROGRESS = new HashMap<>();

    public DistortionAuthorityAbility(String id) {
        super(id, 30f);

        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        canBeShared = false;
        canBeUsedByNPC = false;

        hasDynamicCooldown = true;
        hasDynamicSpirituality = true;
        dynamicCooldown = new LinkedList<>(List.of(5, 7));
        dynamicSpirituality = new LinkedList<>(List.of(6000f, 3200f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 1);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.distortion_authority.unwritten_space",
                "ability.lotmcraft.distortion_authority.reversed_cause",
                "ability.lotmcraft.distortion_authority.inverted_effects",
                "ability.lotmcraft.distortion_authority.exchanged_places",
                "ability.lotmcraft.distortion_authority.space"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;

        switch (selectedAbility) {
            case 0 -> unwrittenSpace(serverLevel, player);
            case 1 -> reversedCause(serverLevel, player);
            case 2 -> invertedFortune(serverLevel, player);
            case 3 -> exchangedPlaces(serverLevel, player);
            case 4 -> distortedSpace(serverLevel, player);
        }
    }

    private void unwrittenSpace(ServerLevel level, ServerPlayer player) {
        EffectManager.playEffect(EffectIds.SPACE_DISTORTION, player.getX(), player.getY(), player.getZ(),
                level, EffectParams.ofDuration(FIELD_DURATION));
        AuthoritySupport.ring(level, player.position(), (float) FIELD_RADIUS, 24);
        level.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.2f, 0.5f);
        player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.the_lines_of_this_place_come", "The lines of this place come apart. Nothing here keeps its shape.").withStyle(ChatFormatting.DARK_PURPLE));

        AtomicBoolean stop = new AtomicBoolean(false);
        int[] ticks = {0};

        ServerScheduler.scheduleUntil(level, () -> {
            if (!player.isAlive() || player.hasDisconnected() || player.level() != level) {
                stop.set(true);
                return;
            }

            ticks[0]++;
            AuthoritySupport.groundCircle(level, player.position(), FIELD_RADIUS, 28);

            if (ticks[0] % FIELD_INTERVAL != 0) return;

            for (LivingEntity target : AuthoritySupport.enemiesNear(player, level, player.position(), FIELD_RADIUS)) {
                if (!target.isAlive()) continue;
                if (AuthoritySupport.resists(player, target)) continue;

                DisorderAbility.randomTeleport(target, 7.0);
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, true, true));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, true, true));
                level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                        target.getX(), target.getY() + 1, target.getZ(), 10, 0.3, 0.4, 0.3, 0.05);
            }

            for (Entity entity : AbilityUtil.getAllNearbyEntities(player, level, player.position(), FIELD_RADIUS)) {
                if (entity instanceof Projectile projectile && projectile.getOwner() != player) {
                    AuthoritySupport.bendProjectile(projectile, player.position());
                }
            }

            player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.6f, 0.6f);
        }, 5, null, stop);

        ServerScheduler.scheduleDelayed(FIELD_DURATION, () -> {
            stop.set(true);
            if (player.level() == level) {
                player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.space_remembers_itself_again", "Space remembers itself again.").withStyle(ChatFormatting.GRAY));
            }
        }, level);
    }

    private void reversedCause(ServerLevel level, ServerPlayer player) {
        AuthorityHandler.deferNextHit(player, 20 * 10);

        AuthoritySupport.ring(level, player.position(), 4f, 20);
        AuthoritySupport.sphere(level, player.getEyePosition(), 1.4, ModParticles.DARKER_FLAME.get(), 26);
        level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1, player.getZ(),
                30, 0.8, 1.0, 0.8, 0.2);
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 0.6f);

        AuthoritySupport.bar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.the_next_wound_dealt_to_you", "The next wound dealt to you is returned to its cause."));
    }


    private void invertedFortune(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 20, 3f);
        if (target == null) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.no_one_in_range_to_be", "No one in range to be distorted.").withColor(0xFF5555));
            AbilityUtil.refund(player, this);
            return;
        }
        if (AuthoritySupport.resists(player, target)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.their_fate_is_written_too_firmly", "Their fate is written too firmly.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }

        int inverted = invertBenefits(target);
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 8, 0, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 10, 1, false, true, true));

        AuthoritySupport.ring(level, target.position(), 3f, 22);
        AuthoritySupport.pillar(level, target.position(), 3.0, 20);
        level.sendParticles(ModParticles.PURPLE_FLAME.get(), target.getX(), target.getY() + 1, target.getZ(),
                25, 0.6, 0.8, 0.6, 0.02);
        level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0f, 0.7f);

        if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.every_blessing_you_carry_turns_against", "Every blessing you carry turns against you."));
        }
        AuthoritySupport.bar(player, (inverted > 0 ? Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.s_blessing_s_crossed_out", "%s blessing(s) crossed out.", String.valueOf(inverted)) : Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.nothing_blessed_in_them_only_their", "Nothing blessed in them. Only their fortune is inverted.")));
    }

    // Turns each beneficial effect into its harmful mirror image.
    private int invertBenefits(LivingEntity target) {
        var beneficial = AuthoritySupport.effectsOf(target, MobEffectCategory.BENEFICIAL);
        for (MobEffectInstance instance : beneficial) {
            int duration = Math.max(instance.getDuration(), 20 * 8);
            int amplifier = instance.getAmplifier();
            var effect = instance.getEffect().value();

            var mirror = mirrorOf(effect);
            if (mirror != null) {
                target.addEffect(new MobEffectInstance(mirror, duration, amplifier, false, true, true));
            }
            target.removeEffect(instance.getEffect());
        }
        return beneficial.size();
    }

    private Holder<MobEffect> mirrorOf(MobEffect effect) {
        if (effect == MobEffects.REGENERATION.value()) return MobEffects.POISON;
        if (effect == MobEffects.MOVEMENT_SPEED.value()) return MobEffects.MOVEMENT_SLOWDOWN;
        if (effect == MobEffects.DAMAGE_BOOST.value()) return MobEffects.WEAKNESS;
        if (effect == MobEffects.DIG_SPEED.value()) return MobEffects.DIG_SLOWDOWN;
        if (effect == MobEffects.ABSORPTION.value()) return MobEffects.WITHER;
        if (effect == MobEffects.HEALTH_BOOST.value()) return MobEffects.WITHER;
        if (effect == MobEffects.NIGHT_VISION.value()) return MobEffects.BLINDNESS;
        if (effect == MobEffects.JUMP.value()) return MobEffects.MOVEMENT_SLOWDOWN;
        if (effect == MobEffects.DAMAGE_RESISTANCE.value()) return MobEffects.WEAKNESS;
        if (effect == MobEffects.FIRE_RESISTANCE.value()) return MobEffects.MOVEMENT_SLOWDOWN;
        if (effect == MobEffects.WATER_BREATHING.value()) return MobEffects.MOVEMENT_SLOWDOWN;
        return null;
    }

    private void exchangedPlaces(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 60, 2f);
        if (target == null || target.level() != level) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.nothing_to_exchange_places_with", "Nothing to exchange places with.").withColor(0xFF5555));
            AbilityUtil.refund(player, this);
            return;
        }
        if (AuthoritySupport.resists(player, target)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.the_distance_between_you_refuses_to", "The distance between you refuses to be rewritten.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }

        Vec3 playerPos = player.position();
        Vec3 targetPos = target.position();

        EffectManager.playEffect(EffectIds.TELEPORTATION, playerPos.x, playerPos.y, playerPos.z, level);
        EffectManager.playEffect(EffectIds.TELEPORTATION, targetPos.x, targetPos.y, targetPos.z, level);

        player.teleportTo(targetPos.x, targetPos.y, targetPos.z);
        target.teleportTo(playerPos.x, playerPos.y, playerPos.z);
        player.resetFallDistance();
        target.resetFallDistance();

        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 4, 1, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 3, 2, false, true, true));

        level.playSound(null, playerPos.x, playerPos.y, playerPos.z, SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1.5f, 0.6f);
        level.sendParticles(ParticleTypes.PORTAL, targetPos.x, targetPos.y + 1, targetPos.z, 40, 0.5, 0.8, 0.5, 0.2);

        if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.you_are_standing_where_your_enemy", "You are standing where your enemy stood a breath ago."));
        }
        player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.your_place_was_never_yours", "\"Your place was never yours.\"").withStyle( ChatFormatting.DARK_PURPLE));
    }

    private void distortedSpace(ServerLevel level, ServerPlayer player) {
        if (releaseOwnSpace(player)) {
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2f, 1.4f);
            player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.that_space_was_never_yours", "\"That space was never yours.\"").withStyle(ChatFormatting.DARK_PURPLE));
            return;
        }

        boolean self = player.isShiftKeyDown();
        LivingEntity target = self ? player : AbilityUtil.getTargetEntity(player, 18, 3f);

        if (target == null) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.no_one_in_range_to_distort", "No one in range to distort.").withColor(0xFF5555));
            AbilityUtil.refund(player, this);
            return;
        }
        if (!self && AuthoritySupport.resists(player, target)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.target_resist_your_distortion", "Target resist your distortion.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }

        Vec3 from = target.position();
        Space space = take(player, target, self, self ? NO_TIMEOUT : TARGET_DURATION);
        if (space == null) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.the_mausoleum_will_not_open", "The mausoleum will not open.").withColor(0xFF5555));
            AbilityUtil.refund(player, this);
            return;
        }

        EffectManager.playEffect(EffectIds.TELEPORTATION, from.x, from.y, from.z, level);
        Vec3 to = space.interior().getCenter();
        EffectManager.playEffect(EffectIds.TELEPORTATION, to.x, to.y, to.z, space.level());
        AuthoritySupport.ring(level, from, 3f, 24);
        AuthoritySupport.ring(space.level(), to, 3f, 24);
        AuthoritySupport.sphere(level, from.add(0, 1, 0), 2.0, ModParticles.PURPLE_FLAME.get(), 28);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.1f, 0.6f);
        space.level().playSound(null, to.x, to.y, to.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.8f, 0.4f);

        if (self) {
            AuthoritySupport.bar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.you_concealed_your_self_in_the", "You concealed your self in the folds of space."));
        } else {
            AuthoritySupport.bar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.you_fold_them_out_of_the", "You fold them out of the world into a space of your own."));
            if (target instanceof ServerPlayer targetPlayer) {
                AuthoritySupport.bar(targetPlayer, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.there_is_nothing_here_but_you", "There is nothing here but you. Not even the world."));
            }
        }
    }




    private static Space take(ServerPlayer owner, LivingEntity target, boolean selfCast, long duration) {
        ServerLevel mausoleum = owner.getServer().getLevel(DIMENSION);
        if (mausoleum == null) return null;

        Space existing = spaceOfOccupant(target.getUUID());
        if (existing != null) release(existing);

        BlockPos min = freeCorner();
        ServerLevel origin = (ServerLevel) target.level();

        List<BlockPos> placed = build(mausoleum, min);
        AABB interior = interiorOf(min);
        AABB shell = shellOf(min);
        long until = duration < 0 ? NO_TIMEOUT : mausoleum.getGameTime() + duration;

        Space space = new Space(owner.getUUID(), target.getUUID(), target.getId(), selfCast,
                origin.dimension(), target.position(), mausoleum, min, interior, shell, until, placed);
        SPACES.add(space);

        Vec3 center = interior.getCenter();
        moveTo(target, mausoleum, center.x, interior.minY, center.z);

        if (target instanceof ServerPlayer victim && canBreakOut(space, victim)) {
            AuthoritySupport.bar(victim, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.this_space_cannot_hold_you_hold", "This space cannot hold you. Hold sneak to tear it open."));
        }
        return space;
    }

    private static boolean releaseOwnSpace(ServerPlayer owner) {
        Space space = selfSpaceOf(owner);
        if (space == null) return false;
        release(space);
        return true;
    }

    private static Space selfSpaceOf(ServerPlayer owner) {
        for (Space space : SPACES) {
            if (space.selfCast() && space.owner().equals(owner.getUUID())) return space;
        }
        return null;
    }

    private static Space spaceOfOccupant(UUID occupant) {
        for (Space space : SPACES) {
            if (space.occupant().equals(occupant)) return space;
        }
        return null;
    }

    private static void release(Space space) {
        SPACES.remove(space);
        ESCAPE_PROGRESS.remove(space.occupant());

        LivingEntity occupant = occupantOf(space);
        if (occupant != null) {
            ServerLevel back = space.level().getServer().getLevel(space.returnDimension());
            if (back == null) back = space.level().getServer().overworld();
            moveTo(occupant, back, space.returnPos().x, space.returnPos().y, space.returnPos().z);
        } else {
            // Nothing left inside to send home; remember the spot in case this was a player who left.
            PENDING_RETURNS.put(space.occupant(), new ReturnPoint(space.returnDimension(), space.returnPos()));
        }

        for (BlockPos pos : space.placed()) {
            space.level().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static LivingEntity occupantOf(Space space) {
        ServerPlayer online = space.level().getServer().getPlayerList().getPlayer(space.occupant());
        if (online != null) return online;

        Entity entity = space.level().getEntity(space.occupantId());
        return entity instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    private static void moveTo(LivingEntity entity, ServerLevel level, double x, double y, double z) {
        if (entity.level() != level && entity.isPassenger()) entity.stopRiding();
        entity.teleportTo(level, x, y, z, Set.of(), entity.getYRot(), entity.getXRot());
        entity.resetFallDistance();
        entity.setDeltaMovement(Vec3.ZERO);
    }

    private static boolean canBreakOut(Space space, ServerPlayer player) {
        if (space.selfCast()) return false;
        if (!BeyonderData.isBeyonder(player)) return false;

        ServerPlayer owner = space.level().getServer().getPlayerList().getPlayer(space.owner());
        if (owner != null && !owner.getUUID().equals(player.getUUID())) {
            int ownerSequence = BeyonderData.getSequence(owner);
            int sequence = BeyonderData.getSequence(player);
            if (sequence > 0 && ownerSequence > 0 && sequence < ownerSequence) return true;
        }

        return SEAL_PATHWAYS.contains(BeyonderData.getPathway(player));
    }

    private static void breakOut(Space space, ServerPlayer player) {
        ESCAPE_PROGRESS.remove(player.getUUID());

        ServerLevel inside = space.level();
        Vec3 at = space.interior().getCenter();
        release(space);

        EffectManager.playEffect(EffectIds.SPACE_FRAGMENTATION, at.x, at.y, at.z, inside, EffectParams.ofDuration(30));
        AuthoritySupport.ring(inside, at, 3f, 24);
        inside.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.3f, 0.7f);
        AuthoritySupport.bar(player, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.you_tear_your_way_out_of", "You tear your way out of the distorted space."));

        ServerPlayer owner = inside.getServer().getPlayerList().getPlayer(space.owner());
        if (owner != null) {
            owner.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.someone_forced_their_way_out_of", "\"Someone forced their way out of the space you made.\"")
                    .withStyle(ChatFormatting.DARK_PURPLE));
            owner.playNotifySound(SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 0.6f);
        }
    }

    private static BlockPos freeCorner() {
        int slot = 0;
        while (true) {
            BlockPos candidate = cornerOf(slot);
            boolean taken = false;
            for (Space space : SPACES) {
                if (space.min().equals(candidate)) {
                    taken = true;
                    break;
                }
            }
            if (!taken) return candidate;
            slot++;
        }
    }

    private static BlockPos cornerOf(int slot) {
        return new BlockPos((slot % SLOTS_PER_ROW) * SLOT_SPACING, FLOOR_Y, (slot / SLOTS_PER_ROW) * SLOT_SPACING);
    }

    private static List<BlockPos> build(ServerLevel level, BlockPos min) {
        BlockState wall = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState light = Blocks.SHROOMLIGHT.defaultBlockState();
        List<BlockPos> placed = new ArrayList<>();

        int size = INNER + 2;
        for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
                place(level, min.offset(dx, 0, dz), wall, placed);
                place(level, min.offset(dx, WALL_HEIGHT + 1, dz), light, placed);
            }
        }

        for (int y = 1; y <= WALL_HEIGHT; y++) {
            for (int dx = 0; dx < size; dx++) {
                for (int dz = 0; dz < size; dz++) {
                    boolean edge = dx == 0 || dz == 0 || dx == size - 1 || dz == size - 1;
                    if (edge) place(level, min.offset(dx, y, dz), wall, placed);
                }
            }
        }

        return placed;
    }

    private static void place(ServerLevel level, BlockPos pos, BlockState state, List<BlockPos> placed) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        placed.add(pos);
    }

    private static AABB interiorOf(BlockPos min) {
        return new AABB(min.getX() + 1, min.getY() + 1, min.getZ() + 1,
                min.getX() + INNER + 1, min.getY() + WALL_HEIGHT + 1, min.getZ() + INNER + 1);
    }

    private static AABB shellOf(BlockPos min) {
        int size = INNER + 2;
        return new AABB(min.getX(), min.getY(), min.getZ(),
                min.getX() + size, min.getY() + WALL_HEIGHT + 2, min.getZ() + size);
    }

    @SubscribeEvent
    private static void onSpaceTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % CHECK_INTERVAL != 0) return;

        for (Space space : List.copyOf(SPACES)) {
            LivingEntity occupant = occupantOf(space);
            long now = space.level().getGameTime();

            if (occupant == null || !occupant.isAlive() || space.expired(now)) {
                release(space);
                continue;
            }

            Vec3 center = space.interior().getCenter();
            boolean inside = space.level().dimension().equals(occupant.level().dimension())
                    && space.interior().inflate(0.05).contains(occupant.position());
            if (!inside) {
                moveTo(occupant, space.level(), center.x, space.interior().minY, center.z);
            }

            if (occupant instanceof ServerPlayer trapped && canBreakOut(space, trapped)) {
                if (!trapped.isShiftKeyDown()) {
                    ESCAPE_PROGRESS.remove(trapped.getUUID());
                } else {
                    int held = ESCAPE_PROGRESS.merge(trapped.getUUID(), CHECK_INTERVAL, Integer::sum);
                    if (held >= ESCAPE_TICKS) {
                        breakOut(space, trapped);
                        continue;
                    }
                    AuthoritySupport.bar(trapped, Component.translatableWithFallback("lotmcraft.msg.distortion_authority_ability.the_space_strains_against_your_will", "The space strains against your will… keep holding."));
                }
            }

            if (space.selfCast() && occupant instanceof ServerPlayer player) {
                BeyonderData.incrementSpirituality(player,
                        BeyonderData.getMaxSpirituality(player) * SPIRITUALITY_PER_CHECK);
                var sanity = player.getData(ModAttachments.SANITY_COMPONENT.get());
                sanity.increaseSanityAndSync(SANITY_PER_CHECK, player);
            }
        }
    }

    private static boolean shielded(LevelAccessor level, BlockPos pos, double margin) {
        if (!(level instanceof ServerLevel serverLevel)) return false;
        Vec3 center = Vec3.atCenterOf(pos);
        for (Space space : SPACES) {
            if (space.level() != serverLevel) continue;
            if (space.shell().inflate(margin).contains(center)) return true;
        }
        return false;
    }

    @SubscribeEvent
    private static void onSpaceBreak(BlockEvent.BreakEvent event) {
        if (shielded(event.getLevel(), event.getPos(), 0)) event.setCanceled(true);
    }

    @SubscribeEvent
    private static void onSpacePlace(BlockEvent.EntityPlaceEvent event) {
        if (shielded(event.getLevel(), event.getPos(), 0)) event.setCanceled(true);
    }

    @SubscribeEvent
    private static void onSpaceExplosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        event.getAffectedBlocks().removeIf(pos -> shielded(level, pos, 0));
    }

    @SubscribeEvent
    private static void onSpacePiston(PistonEvent.Pre event) {
        if (shielded(event.getLevel(), event.getPos(), 2)) event.setCanceled(true);
    }

    @SubscribeEvent
    private static void onSpaceLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        Space space = spaceOfOccupant(player.getUUID());
        if (space == null) return;

        PENDING_RETURNS.put(player.getUUID(), new ReturnPoint(space.returnDimension(), space.returnPos()));
        SPACES.remove(space);
        for (BlockPos pos : space.placed()) {
            space.level().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @SubscribeEvent
    private static void onSpaceLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        ReturnPoint pending = PENDING_RETURNS.remove(player.getUUID());
        if (pending != null) {
            ServerLevel back = player.getServer().getLevel(pending.dimension());
            if (back == null) back = player.getServer().overworld();
            moveTo(player, back, pending.pos().x, pending.pos().y, pending.pos().z);
            return;
        }

        if (!player.level().dimension().equals(DIMENSION)) return;
        if (spaceOfOccupant(player.getUUID()) != null) return;

        ServerLevel overworld = player.getServer().overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        moveTo(player, overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5);
    }
}
