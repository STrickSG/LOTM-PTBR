package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.block.custom.SefirahBlock;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.PendingTeleportRequests;
import de.jakob.lotm.network.packets.handlers.TeleportUse;
import de.jakob.lotm.network.packets.toClient.OpenCoordinateScreenPacket;
import de.jakob.lotm.network.packets.toClient.OpenMatterCreationPacket;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MatterAuthorityAbility extends SelectableAbility {
    public static final String ID = "matter_authority_ability";
    public static final float CREATION_COST = 25f;
    private static final float BOMB_FACTOR = 4f;
    private static final double BALL_RADIUS = 12;
    private static final int BALL_PULSE = 20;
    private static final int BALL_STUN_INTERVAL = 100;
    private static final int BALL_STUN = 40;
    private static final float BALL_RESISTANCE = 0.6f;
    private static final float BALL_DRAIN = 40f;
    private static final float BALL_FLY_SPEED = 2.4f;
    private static final double BALL_WALK_SPEED = 3;
    private static final ResourceLocation BALL_SPEED_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "ball_lightning_speed");
    private static final int FLOOD_RANGE = 40;
    private static final int FLOOD_TRAVEL = 20;
    private static final int FLOOD_TICKS = 20 * 15;
    private static final int FLOOD_SHELL = 2;
    private static final List<Block> FLOOD_BLOCKS = List.of(
            Blocks.DIRT, Blocks.STONE, Blocks.COBBLESTONE, Blocks.OAK_PLANKS, Blocks.WHITE_WOOL,
            Blocks.CLAY, Blocks.ANDESITE, Blocks.SANDSTONE, Blocks.SPRUCE_LOG, Blocks.TERRACOTTA);
    private static final Map<UUID, UUID> BALLS = new ConcurrentHashMap<>();
    private static final double BOMB_SPEED = 25;
    private static final int BOMB_TICKS = 8;

    public MatterAuthorityAbility(String id) {
        super(id, 2, "explosion");
        optimalDistance = 20.0f;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4000f));

        baseDamage = 23.2f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 4000;
    }

    @Override
    public float getInflatedSpiritualityCost(LivingEntity entity, ServerLevel level, int seq) {
        if (!(entity instanceof Player)) return super.getInflatedSpiritualityCost(entity, level, seq);
        return switch (getCastSubAbilityIndex(entity)) {
            case 0 -> 0;
            case 1 -> BALLS.containsKey(entity.getUUID()) ? 0f : 2000f;
            case 2 -> 300;
            case 3 -> 1000;
            default -> 2500;
        };
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.matter_authority.create",
                "ability.lotmcraft.matter_authority.lightning_transformation",
                "ability.lotmcraft.matter_authority.matter_bomb",
                "ability.lotmcraft.matter_authority.energy_current",
                "ability.lotmcraft.matter_authority.flood_of_matter"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> {
                if (entity instanceof ServerPlayer player) PacketHandler.sendToPlayer(player, new OpenMatterCreationPacket());
            }
            case 1 -> toggleBall(serverLevel, entity);
            case 2 -> matterBomb(serverLevel, entity);
            case 3 -> energyCurrent(serverLevel, entity);
            case 4 -> flood(serverLevel, entity);
        }
    }

    private BlockState heldBlock(LivingEntity entity) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = entity.getItemInHand(hand);
            if (stack.getItem() instanceof BlockItem blockItem) {
                if (entity instanceof Player player && !player.isCreative()) stack.shrink(1);
                return blockItem.getBlock().defaultBlockState();
            }
        }
        return entity instanceof Player ? null : Blocks.STONE.defaultBlockState();
    }

    private void matterBomb(ServerLevel level, LivingEntity entity) {
        BlockState block = heldBlock(entity);
        if (block == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.matter_authority.no_block").withColor(0xFF4a23e8));
            return;
        }

        float damage = baseDamage * BOMB_FACTOR;
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        Vec3 direction = entity.getLookAngle().normalize();
        Vec3[] position = {entity.getEyePosition().add(direction.scale(1.5))};
        Set<UUID> hit = new HashSet<>();
        BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, block);

        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3f, 1.4f);
        Vec3 start = position[0], end = start.add(direction.scale(BOMB_SPEED * BOMB_TICKS));
        EffectManager.playEffect(EffectIds.MATTER_BOMB, start.x, start.y, start.z, level, null, false,
                EffectParams.directionWithParams(BOMB_TICKS, start.x, start.y, start.z, end.x, end.y, end.z, Block.getId(block)));

        ServerScheduler.scheduleForDuration(0, 1, BOMB_TICKS, () -> {
            Vec3 from = position[0];
            Vec3 to = from.add(direction.scale(BOMB_SPEED));
            for (double d = 0; d <= BOMB_SPEED; d += 0.5) {
                Vec3 point = from.add(direction.scale(d));
                if (d % 1.0 == 0) level.sendParticles(particle, point.x, point.y, point.z, 1, 0.3, 0.3, 0.3, 0.1);
                if (griefing) {
                    for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(point.add(-1.2, -1.2, -1.2)), BlockPos.containing(point.add(1.2, 1.2, 1.2)))) {
                        BlockState state = level.getBlockState(pos);
                        if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || pos.getCenter().distanceToSqr(point) > 1.44 * 1.44) continue;
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                }
                for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, point, 1.8)) {
                    if (!hit.add(target.getUUID())) continue;
                    target.hurt(ModDamageTypes.source(level, ModDamageTypes.IMPACT, entity), damage);
                    target.setDeltaMovement(direction.scale(3).add(0, 0.6, 0));
                    target.hurtMarked = true;
                    FxHandler.play(level, "explosion", target.position().add(0, target.getBbHeight() / 2, 0), 1.2);
                }
            }
            level.playSound(null, BlockPos.containing(to), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5f, 1.6f);
            position[0] = to;
        }, () -> FxHandler.play(level, "explosion", position[0], 2), level);
    }

    public static boolean creatable(Item item) {
        if (!(item instanceof BlockItem blockItem) || item instanceof BeyonderCharacteristicItem || item instanceof BeyonderPotion || item == Items.AIR) return false;
        Block block = blockItem.getBlock();
        return !(block instanceof SefirahBlock) && !(block instanceof GameMasterBlock) && block.defaultDestroyTime() >= 0;
    }

    public static void create(ServerPlayer player, ResourceLocation id, int count) {
        if (!"tyrant".equals(BeyonderData.getPathway(player)) || BeyonderData.getSequence(player) > 0) return;
        Item item = BuiltInRegistries.ITEM.get(id);
        if (!creatable(item)) return;
        int amount = Math.max(1, Math.min(count, item.getDefaultMaxStackSize()));
        float cost = CREATION_COST * amount;
        if (!player.isCreative()) {
            if (BeyonderData.getSpirituality(player) < cost) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.matter_authority.no_spirituality").withColor(0xFF4a23e8));
                return;
            }
            BeyonderData.reduceSpirituality(player, cost);
        }
        ItemStack stack = new ItemStack(item, amount);
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1, player.getZ(), 20, 0.4, 0.5, 0.4, 0.1);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.4f);
    }

    public static boolean ball(LivingEntity entity) {
        return BALLS.containsKey(entity.getUUID());
    }

    private void toggleBall(ServerLevel level, LivingEntity entity) {
        if (BALLS.containsKey(entity.getUUID())) {
            endBall(entity);
            return;
        }

        float damage = baseDamage;
        UUID[] task = new UUID[1];
        int[] tick = {0};
        BALLS.put(entity.getUUID(), EffectManager.playMovableEffect(EffectIds.BALL_LIGHTNING_FORM, level, entity));
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(BALL_SPEED_ID)) speed.addTransientModifier(new AttributeModifier(BALL_SPEED_ID, BALL_WALK_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        transformation.setTransformedAndSync(true, entity);
        transformation.setTransformationIndexAndSync(TransformationComponent.TransformationType.ENERGY, entity);
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 3f, 1.4f);
        level.playSound(null, entity.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 3f, 1.2f);

        task[0] = ServerScheduler.scheduleUntil(level, () -> {
            int now = tick[0]++;
            if (!(entity.level() instanceof ServerLevel current)) return;
            if (entity instanceof ServerPlayer player) {
                player.getAbilities().mayfly = true;
                player.getAbilities().flying = true;
                player.getAbilities().setFlyingSpeed(BALL_FLY_SPEED);
                player.onUpdateAbilities();
                if (now % BALL_PULSE == 0 && !player.isCreative()) {
                    if (BeyonderData.getSpirituality(player) < BALL_DRAIN) {
                        endBall(entity);
                        return;
                    }
                    BeyonderData.reduceSpirituality(player, BALL_DRAIN);
                }
            }
            if (now % BALL_PULSE != 0) return;
            Vec3 center = entity.getBoundingBox().getCenter();
            boolean stun = now % BALL_STUN_INTERVAL == 0;
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, current, center, BALL_RADIUS)) {
                if (!AbilityUtil.mayDamage(entity, target)) continue;
                target.invulnerableTime = 0;
                LightningAbility.smite(current, entity, target, damage);
                EffectManager.playEffect(EffectIds.LIGHTNING_DISCHARGE, target.getX(), target.getY(), target.getZ(), current, EffectParams.ofParams(target.getBbHeight()));
                if (stun) LightningAbility.stun(target, BALL_STUN);
            }
        }, 1, () -> endBall(entity), () -> !BALLS.containsKey(entity.getUUID()) || !entity.isAlive(), () -> 1.0);
    }

    private static void endBall(LivingEntity entity) {
        UUID fx = BALLS.remove(entity.getUUID());
        if (fx == null) return;
        if (entity.level() instanceof ServerLevel level) EffectManager.cancelEffect(fx, level);
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(BALL_SPEED_ID);
        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if (transformation.isTransformed() && transformation.getTransformationIndex() == TransformationComponent.TransformationType.ENERGY.getIndex()) transformation.setTransformedAndSync(false, entity);
        if (entity instanceof ServerPlayer player) {
            if (!player.isCreative() && !player.isSpectator()) player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.getAbilities().setFlyingSpeed(0.05f);
            player.onUpdateAbilities();
        }
        entity.level().playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 2f, 1.4f);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (ball(event.getEntity())) event.setAmount(event.getAmount() * BALL_RESISTANCE);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        endBall(event.getEntity());
    }

    private void energyCurrent(ServerLevel level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return;
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1, player.getZ(), 60, 0.4, 1, 0.4, 0.4);
        PendingTeleportRequests.arm(player, TeleportUse.TELEPORTATION, Double.POSITIVE_INFINITY, 20 * 30);
        PacketHandler.sendToPlayer(player, new OpenCoordinateScreenPacket("teleportation"));
    }

    private void flood(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, FLOOD_RANGE, 3);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.matter_authority.no_target").withColor(0xFF4a23e8));
            return;
        }

        Vec3 from = entity.position();
        Map<BlockPos, BlockState> placed = new ConcurrentHashMap<>();
        level.playSound(null, entity.blockPosition(), SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 3f, 0.5f);
        int[] tick = {0};
        TargetLock.drop(entity, target, ServerScheduler.scheduleForDuration(0, 1, FLOOD_TRAVEL, () -> {
            double progress = (tick[0]++ + 1) / (double) FLOOD_TRAVEL;
            Vec3 front = from.lerp(target.position(), progress);
            for (int i = 0; i < 6; i++) {
                BlockState state = randomBlock();
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), front.x, front.y + 0.5, front.z, 12, 1.2, 0.6, 1.2, 0.1);
            }
            level.playSound(null, BlockPos.containing(front), SoundEvents.ROOTED_DIRT_PLACE, SoundSource.PLAYERS, 1.5f, 0.6f);
        }, () -> seal(level, target, placed), level));
    }

    private BlockState randomBlock() {
        return FLOOD_BLOCKS.get(random.nextInt(FLOOD_BLOCKS.size())).defaultBlockState();
    }

    private void seal(ServerLevel level, LivingEntity target, Map<BlockPos, BlockState> placed) {
        BlockPos base = target.blockPosition();
        int height = Math.max(2, (int) Math.ceil(target.getBbHeight()));
        List<BlockPos> shell = new ArrayList<>();
        for (int x = -FLOOD_SHELL; x <= FLOOD_SHELL; x++) {
            for (int y = -1; y <= height; y++) {
                for (int z = -FLOOD_SHELL; z <= FLOOD_SHELL; z++) {
                    boolean edge = Math.abs(x) == FLOOD_SHELL || Math.abs(z) == FLOOD_SHELL || y == -1 || y == height;
                    if (!edge) continue;
                    BlockPos pos = base.offset(x, y, z);
                    if (floodable(level, pos)) shell.add(pos);
                }
            }
        }

        Map<BlockPos, BlockState> original = new HashMap<>();
        Runnable fill = () -> {
            for (BlockPos pos : shell) {
                if (!floodable(level, pos)) continue;
                original.putIfAbsent(pos, level.getBlockState(pos));
                BlockState state = randomBlock();
                level.setBlockAndUpdate(pos, state);
                placed.put(pos, state);
            }
        };
        fill.run();
        level.playSound(null, base, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 3f, 0.5f);
        ServerScheduler.scheduleForDuration(20, 20, FLOOD_TICKS, fill, () -> {
            for (Map.Entry<BlockPos, BlockState> entry : placed.entrySet()) {
                if (!level.getBlockState(entry.getKey()).is(entry.getValue().getBlock())) continue;
                BlockState before = original.get(entry.getKey());
                boolean restore = before != null && before.getFluidState().isEmpty() && !before.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && before.canSurvive(level, entry.getKey());
                level.setBlockAndUpdate(entry.getKey(), restore ? before : Blocks.AIR.defaultBlockState());
            }
        }, level);
    }

    private static boolean floodable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.canBeReplaced()) return true;
        return state.getCollisionShape(level, pos).isEmpty() && !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0;
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 40)) return -1;
        if (npcHasSub(entity, 4) && random.nextInt(3) == 0) return 4;
        return npcHasSub(entity, 2) ? 2 : -1;
    }
}
