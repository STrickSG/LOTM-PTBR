package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.StrataAbility;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.gui.custom.introspect.IntrospectMenuProvider;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AbilityWheelHelper;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber
public class CorrosionAbility extends Ability {

    private static final double RADIUS = 10.0;
    private static final int DURATION_TICKS = 400;
    private static final int FIRST_ACTION_DELAY = 20;
    private static final int ACTION_INTERVAL = 40;
    private static final float  IMPACT_DAMAGE      = 8.0f;
    private static final double IMPACT_KNOCKBACK   = 0.6;


    public static final RandomSource RANDOM = RandomSource.create();

    private record Corroded(
            LivingEntity entity,
            UUID source,
            long untilTick,
            long nextActionAt,
            int interval
    ) {}

    private static final Map<UUID, Corroded> ACTIVE = new ConcurrentHashMap<>();
    private static final Random ACTION_RANDOM = new Random();

    public static void clearServerState() {
        ACTIVE.clear();
    }

    public CorrosionAbility(String id) {
        super(id, 0);
        optimalDistance = 4.0f;
        hasDynamicCooldown = true;
        hasDynamicSpirituality = true;
        dynamicCooldown = new LinkedList<>(List.of(2, 3, 3, 4, 4, 5, 5));
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 2000f, 1500f, 700f, 500f, 300f, 200f));
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        long until = serverLevel.getGameTime() + DURATION_TICKS;
        int damaged   = 0;
        int corrupted = 0;

        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel,
                entity.position(), RADIUS)) {

            if (target == entity) continue;
            if (target.isAlliedTo(entity)) continue;

            boolean hit = target.hurt(
                    ModDamageTypes.source(level, ModDamageTypes.BEYONDER_GENERIC, entity),
                    IMPACT_DAMAGE
            );
            if (hit) damaged++;

            double dx = entity.getX() - target.getX();
            double dz = entity.getZ() - target.getZ();
            if (dx * dx + dz * dz > 1.0E-4) {
                target.knockback(IMPACT_KNOCKBACK, dx, dz);
                target.hurtMarked = true;
            }
            FxHandler.playOnBody(serverLevel, "corrosion_mark", target);

            if (!canCorrode(entity, target)) continue;

            corrupt(target, entity, until, FIRST_ACTION_DELAY, ACTION_INTERVAL);
            corrupted++;

            if (target instanceof ServerPlayer sp) {
                AbilityUtil.sendActionBar(sp, Component.translatableWithFallback("lotmcraft.msg.corrosion_ability.dark_greedy_thoughts_cloud_your_mind", "§8Dark, greedy thoughts cloud your mind…"));
            }
        }
        serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0f, 0.6f);
        FxHandler.playAtFeet(serverLevel, "corrosion_spread", entity, 1.0);

        if (entity instanceof ServerPlayer player && (damaged > 0 || corrupted > 0)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.corrosion_ability.corrosion_s_hit_s_corrupted", "§5Corrosion: §f%s hit, §5%s corrupted.", String.valueOf(damaged), String.valueOf(corrupted)));
        }
    }

    private boolean canCorrode(LivingEntity player, LivingEntity target) {
        if(!BeyonderData.isBeyonder(target)) return true;
        return (RANDOM.nextDouble() < BlackEmperorEloquenceAbility.calculateMultiplier(BeyonderData.getSequence(player), BeyonderData.getSequence(target)));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 6);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            tick(level);
        }
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        Entity attackerEntity = event.getSource().getEntity();
        if (attackerEntity == null) return;
        if (!(attackerEntity instanceof LivingEntity attacker)) return;
        if (!isCorroded(attacker.getUUID())) return;

        if (!(attacker.level() instanceof ServerLevel sl)) return;
        if (attacker instanceof ServerPlayer sp) {
            forcePlayerAction(sp, sl);
            event.setAmount(event.getAmount()/2);
            AbilityUtil.sendActionBar(sp, Component.translatableWithFallback("lotmcraft.msg.corrosion_ability.you_can_t_focus_the_thought", "§8You can't focus, the thought slips away…"));
        } else event.setCanceled(true);
    }


    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;

        UUID source = getSourceId(mob.getUUID());
        if (source == null) return;

        LivingEntity newTarget = event.getNewAboutToBeSetTarget();
        if (newTarget == null) return;
        if (newTarget instanceof ServerPlayer) {
            event.setNewAboutToBeSetTarget(null);
            return;
        }

        if (newTarget.getUUID().equals(source)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        remove(event.getEntity().getUUID());
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 8);
    }

    private static void tick(ServerLevel level) {
        long now = level.getGameTime();

        for (UUID id : new ArrayList<>(ACTIVE.keySet())) {
            Corroded c = ACTIVE.get(id);
            if (c == null) continue;

            LivingEntity entity = c.entity();

            if (entity == null || !entity.isAlive() || now >= c.untilTick()) {
                ACTIVE.remove(id);
                continue;
            }

            if (entity.level() != level) continue;

            if (entity instanceof Mob mob) {
                LivingEntity current = mob.getTarget();
                if (current instanceof Player
                        || (current != null && current.getUUID().equals(c.source()))) {
                    mob.setTarget(null);
                    mob.getNavigation().stop();
                }
            }

            if (now >= c.nextActionAt()) {
                fireAction(c, level);
                ACTIVE.put(id, new Corroded(entity, c.source(),
                        c.untilTick(), now + c.interval(), c.interval()));
            }
        }
    }

    private static void corrupt(LivingEntity entity, LivingEntity player,
                                long untilTick, int firstDelay, int interval) {
        long now = entity.level().getGameTime();
        ACTIVE.put(entity.getUUID(),
                new Corroded(entity, player.getUUID(), untilTick, now + firstDelay, interval));
    }

    private static boolean isCorroded(UUID id) { return ACTIVE.containsKey(id); }

    private static UUID getSourceId(UUID id) {
        Corroded c = ACTIVE.get(id);
        return c == null ? null : c.source();
    }

    private static void remove(UUID id) { ACTIVE.remove(id); }

    private static void fireAction(Corroded c, ServerLevel level) {
        LivingEntity entity = c.entity();
        if (entity == null) return;
        ServerPlayer emperor = level.getServer().getPlayerList().getPlayer(c.source());
        int emperorSequence = emperor == null ? 9 : BeyonderData.getSequence(emperor);

        if (entity instanceof ServerPlayer player) {
            forcePlayerAction(player, level);
            if (emperorSequence <= 3) sealOneAbility(player);
        } else if (entity instanceof Mob mob) {
            forceMobAction(mob);
        }

        if (emperorSequence <= 1 && emperor != null) spread(c, emperor, level);
    }

    private static void sealOneAbility(ServerPlayer target) {
        if (!BeyonderData.isBeyonder(target)) return;
        Set<Ability> pool = LOTMCraft.abilityHandler.getByPathwayAndSequence(BeyonderData.getPathway(target, true), BeyonderData.getSequence(target));
        if (pool == null || pool.isEmpty()) return;
        List<Ability> usable = new ArrayList<>(pool);
        Ability picked = usable.get(ACTION_RANDOM.nextInt(usable.size()));
        target.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT)
                .disableSpecificAbilityForTime(picked.getId(), "corrosion", 120);
    }

    private static void spread(Corroded c, LivingEntity emperor, ServerLevel level) {
        LivingEntity body = c.entity();
        if (body == null || !body.isAlive()) return;
        LivingEntity nearest = null;
        double best = 6.0 * 6.0;
        for (LivingEntity other : AbilityUtil.getNearbyEntities(body, level, body.position(), 6.0)) {
            if (other == body || !other.isAlive()) continue;
            if (other.getUUID().equals(emperor.getUUID())) continue;
            if (ACTIVE.containsKey(other.getUUID())) continue;
            if (other.isAlliedTo(body)) continue;
            double distance = other.distanceToSqr(body);
            if (distance >= best) continue;
            best = distance;
            nearest = other;
        }
        if (nearest == null) return;
        long now = level.getGameTime();
        long left = Math.max(40L, (c.untilTick() - now) / 2);
        corrupt(nearest, emperor, now + left, FIRST_ACTION_DELAY, ACTION_INTERVAL);
    }

    private static void forcePlayerAction(ServerPlayer player, ServerLevel level) {
        int roll = ACTION_RANDOM.nextInt(100);

        if      (roll < 22) forceSwing(player);
        else if (roll < 37) forceCrouch(player);
        else if (roll < 49) forceHotbarSwap(player);
        else if (roll < 61) forceItemUse(player, level);
        else if (roll < 71) forceDropItem(player);
        else if (roll < 83) forceDropArmor(player);
        else if (roll < 93) forceBlockPlace(player, level);
        else                forceOpenGui(player);

        FxHandler.playOnBody(level, "corrosion_mark", player);
    }

    private static void forceMobAction(Mob mob) {
        int roll = ACTION_RANDOM.nextInt(10);

        if (roll < 4) {
            mob.setTarget(null);
            Vec3 look = mob.getLookAngle();
            double dx = look.x * 4 + (ACTION_RANDOM.nextDouble() * 8 - 4);
            double dz = look.z * 4 + (ACTION_RANDOM.nextDouble() * 8 - 4);
            mob.getNavigation().moveTo(mob.getX() + dx, mob.getY(), mob.getZ() + dz, 1.3);
        } else if (roll < 9) {
            LivingEntity nearest = findNearestOtherMob(mob);
            mob.setTarget(nearest);
        } else {
            if (mob.getHealth() > 4.0f) {
                mob.hurt(ModDamageTypes.source(mob.level(), ModDamageTypes.BEYONDER_GENERIC), ACTION_RANDOM.nextInt(1, 5));
            }
        }
    }

    private static LivingEntity findNearestOtherMob(Mob mob) {
        return mob.level().getEntitiesOfClass(LivingEntity.class,
                        mob.getBoundingBox().inflate(12.0),
                        e -> e != mob && e instanceof Mob && e.isAlive())
                .stream()
                .min(Comparator.comparingDouble(a -> a.distanceToSqr(mob)))
                .orElse(null);
    }

    private static void forceItemUse(ServerPlayer player, ServerLevel level) {
        var inv = player.getInventory();

        int foundSlot = -1;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.has(DataComponents.FOOD)
                    || stack.getItem() instanceof PotionItem) {
                foundSlot = i;
                break;
            }
        }
        if (foundSlot < 0) return;

        if (player.isUsingItem()) {
            player.stopUsingItem();
        }

        if (foundSlot < 9) {
            inv.selected = foundSlot;
        } else {
            ItemStack food    = inv.getItem(foundSlot);
            ItemStack current = inv.getItem(inv.selected);
            inv.setItem(inv.selected, food);
            inv.setItem(foundSlot, current);
        }

        player.connection.send(new ClientboundSetCarriedItemPacket(inv.selected));

        ItemStack toUse = player.getMainHandItem();
        if (toUse.isEmpty()) return;
        player.getCooldowns().removeCooldown(toUse.getItem());

        level.getServer().execute(() -> {
            if (!player.isAlive()) return;
            if (!isCorroded(player.getUUID())) return;
            if (player.isUsingItem()) return;
            player.startUsingItem(InteractionHand.MAIN_HAND);
        });
    }

    private static void forceDropItem(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            held = player.getOffhandItem();
            if (held.isEmpty()) return;
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        } else {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        ItemEntity drop = player.spawnAtLocation(held.copy(), 1.0f);
        if (drop != null) { drop.setPickUpDelay(40); drop.setThrower(player); }
    }

    private static void forceOpenGui(ServerPlayer player) {
        if(!BeyonderData.isBeyonder(player))
            return;

        int sequence = BeyonderData.getSequence(player, false, true);
        String pathway = BeyonderData.getPathway(player, true);
        float digestionProgress = BeyonderData.getDigestionProgress(player);

        SanityComponent sanityComponent = player.getData(ModAttachments.SANITY_COMPONENT);
        float sanity = sanityComponent.getSanity();

        AbilityWheelHelper.removeUnusableAbilities(player);

        player.openMenu(new IntrospectMenuProvider(sequence, pathway, digestionProgress, sanity, StrataAbility.getStacks(player)), buf -> {
            buf.writeInt(sequence);
            buf.writeUtf(pathway);
        });
    }

    private static void forceSwing(ServerPlayer player) {
        player.swing(InteractionHand.MAIN_HAND, true);
    }

    private static void forceCrouch(ServerPlayer player) {
        player.setShiftKeyDown(!player.isShiftKeyDown());
    }

    private static void forceDropArmor(ServerPlayer player) {
        var inv = player.getInventory();

        int start = ACTION_RANDOM.nextInt(4);
        for (int i = 0; i < 4; i++) {
            int slot = 36 + ((start + i) % 4);
            ItemStack armor = inv.getItem(slot);
            if (armor.isEmpty()) continue;

            inv.setItem(slot, ItemStack.EMPTY);

            ItemEntity drop = player.spawnAtLocation(armor.copy(), 0.4f);
            if (drop != null) {
                drop.setPickUpDelay(60);
                drop.setThrower(player);
            }

            player.level().playSound(null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ARMOR_EQUIP_GENERIC.value(),
                    SoundSource.PLAYERS, 0.8f, 0.6f);
            return;
        }
    }

    private static void forceBlockPlace(ServerPlayer player, ServerLevel level) {
        var inv = player.getInventory();

        int slot = -1;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!(s.getItem() instanceof BlockItem blockItem)) continue;

            var block = blockItem.getBlock();
            if (block == Blocks.BEACON) continue;
            if (block == Blocks.SPAWNER) continue;
            if (block.defaultBlockState().is(BlockTags.SHULKER_BOXES)) continue;
            if (s.has(DataComponents.BLOCK_ENTITY_DATA)) continue;
            if (s.has(DataComponents.CONTAINER)) continue;
            if (s.has(DataComponents.BEES)) continue;
            if (s.has(DataComponents.BANNER_PATTERNS)) continue;
            if (block.defaultBlockState().hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) continue;
            if (block.defaultBlockState().hasProperty(BlockStateProperties.BED_PART)) continue;

            slot = i;
            break;
        }
        if (slot < 0) return;

        ItemStack stack = inv.getItem(slot);
        BlockItem blockItem = (BlockItem) stack.getItem();
        BlockState placeState = blockItem.getBlock().defaultBlockState();

        for (int attempt = 0; attempt < 8; attempt++) {
            int dx = ACTION_RANDOM.nextInt(7) - 3;
            int dy = ACTION_RANDOM.nextInt(3);
            int dz = ACTION_RANDOM.nextInt(7) - 3;
            BlockPos target = player.blockPosition().offset(dx, dy, dz);

            if (!level.getBlockState(target).canBeReplaced()) continue;
            if (!level.mayInteract(player, target)) continue;
            if (!placeState.canSurvive(level, target)) continue;
            if (target.equals(player.blockPosition())
                    || target.equals(player.blockPosition().above())) continue;
            BlockPos below = target.below();
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) continue;

            level.setBlockAndUpdate(target, placeState);
            stack.shrink(1);
            if (stack.isEmpty()) inv.setItem(slot, ItemStack.EMPTY);

            level.playSound(null, target,
                    placeState.getSoundType().getPlaceSound(),
                    SoundSource.BLOCKS, 1.0f, 1.0f);
            return;
        }
    }

    private static void forceHotbarSwap(ServerPlayer player) {
        int newSlot = ACTION_RANDOM.nextInt(9);
        player.getInventory().selected = newSlot;
        player.connection.send(new ClientboundSetCarriedItemPacket(newSlot));
    }
}