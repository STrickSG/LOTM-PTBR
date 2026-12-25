package de.jakob.lotm.beyonders.permanentWounds;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AllyComponent;
import de.jakob.lotm.attachments.PendingAllyRemovalComponent;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.MentalEnhancementsTyrantAbility;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraft.world.entity.player.Inventory;
import java.util.Set;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class MentalIllnessHandler {
    private static final String HALLUCINATION_TAG = "lotmcraft_hallucination";
    private static final Map<UUID, UUID> HALLUCINATIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> HALLUCINATION_EXPIRY = new ConcurrentHashMap<>();
    private static final Map<UUID, Desire> DESIRES = new ConcurrentHashMap<>();
    private static final List<EntityType<? extends Mob>> PHANTOMS = List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.HUSK, EntityType.STRAY, EntityType.ENDERMAN, EntityType.WITHER_SKELETON, EntityType.WOLF, EntityType.PIG);
    private static final int PARANOIA_MESSAGES = 8;
    private static final int PARANOIA_ALLY_INTERVAL = 3600;
    private static final int HALLUCINATION_LIFETIME = 1200;
    private static final int SLEEPLESS_TICKS = 72000;
    private static final int MANIA_TIME = 3600;
    private static final Set<UUID> REFUSED_MEALS = ConcurrentHashMap.newKeySet();
    private static final double MANIA_RANGE = 16;

    private record Desire(UUID holder, String holderName, Item item, long deadline) {
    }

    private MentalIllnessHandler() {
    }

    public static UUID hallucinationOwner(Entity entity) {
        if (entity instanceof Projectile projectile && projectile.getOwner() != null) return HALLUCINATIONS.get(projectile.getOwner().getUUID());
        return HALLUCINATIONS.get(entity.getUUID());
    }

    private static WoundData.MentalInjury illness(WoundData data, MentalInjuryType type) {
        for (WoundData.MentalInjury injury : data.mentalInjuries()) {
            if (type.id().equals(injury.type()) && injury.severity() != WoundData.Severity.MINOR) return injury;
        }
        return null;
    }

    private static void whisper(ServerPlayer player, Component message) {
        AbilityUtil.sendActionBar(player, message.copy().withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (!Wounds.enabled(player.level()) || player.isCreative() || player.isSpectator()) return;
        WoundData data = Wounds.get(player);
        WoundData.MentalInjury dementia = MentalEnhancementsTyrantAbility.resistsDementia(player) ? null : illness(data, MentalInjuryType.DEMENTIA);
        if (dementia == null && player.tickCount % 100 == 0) remember(player);
        if (data.mentalInjuries().isEmpty()) {
            DESIRES.remove(player.getUUID());
            return;
        }
        if (dementia != null && player.tickCount % 1200 == 0) forget(player, dementia);
        WoundData.MentalInjury paranoia = illness(data, MentalInjuryType.PARANOIA);
        if (paranoia != null) paranoia(player, paranoia);
        WoundData.MentalInjury hallucinations = illness(data, MentalInjuryType.HALLUCINATIONS);
        if (hallucinations != null && player.tickCount % 400 == 0) hallucinate(player, hallucinations);
        WoundData.MentalInjury insomnia = illness(data, MentalInjuryType.INSOMNIA);
        if (insomnia != null && player.tickCount % 1200 == 0) insomnia(player, insomnia);
        WoundData.MentalInjury mania = illness(data, MentalInjuryType.MANIA);
        if (mania != null) mania(player, mania);
        else DESIRES.remove(player.getUUID());
    }

    private static void paranoia(ServerPlayer player, WoundData.MentalInjury injury) {
        RandomSource random = player.getRandom();
        if (player.tickCount % 1200 == 0 && random.nextFloat() < 0.3f + injury.severity().ordinal() * 0.15f) {
            whisper(player, Component.translatable("lotm.mental.paranoia.message." + random.nextInt(PARANOIA_MESSAGES)));
        }
        if (player.tickCount % PARANOIA_ALLY_INTERVAL != 0) return;
        List<AllyComponent.AllyInfo> allies = new ArrayList<>(AllyUtil.getAllAllies(player));
        if (allies.isEmpty()) return;
        AllyComponent.AllyInfo chosen = allies.get(random.nextInt(allies.size()));
        LivingEntity loaded = null;
        if (player.getServer() != null) {
            for (ServerLevel level : player.getServer().getAllLevels()) {
                if (level.getEntity(chosen.uuid()) instanceof LivingEntity living) {
                    loaded = living;
                    break;
                }
            }
        }
        if (loaded != null) AllyUtil.removeAllies(player, loaded, false);
        else {
            AllyUtil.removeAllyOneWay(player, chosen.uuid());
            if (player.getServer() != null) PendingAllyRemovalComponent.get(player.getServer()).add(chosen.uuid(), player.getUUID());
        }
        whisper(player, Component.translatable("lotm.mental.paranoia.ally_removed", chosen.playerName()));
    }

    private static void hallucinate(ServerPlayer player, WoundData.MentalInjury injury) {
        RandomSource random = player.getRandom();
        if (random.nextFloat() >= 0.1f + injury.severity().ordinal() * 0.1f) return;
        ServerLevel level = player.serverLevel();
        EntityType<? extends Mob> type = PHANTOMS.get(random.nextInt(PHANTOMS.size()));
        for (int attempt = 0; attempt < 10; attempt++) {
            BlockPos pos = player.blockPosition().offset(random.nextInt(17) - 8, random.nextInt(7) - 3, random.nextInt(17) - 8);
            if (pos.distSqr(player.blockPosition()) < 16 || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;
            if (!level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) continue;
            Mob mob = type.create(level);
            if (mob == null) return;
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360f, 0f);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            mob.getPersistentData().putBoolean(HALLUCINATION_TAG, true);
            mob.setPersistenceRequired();
            HALLUCINATIONS.put(mob.getUUID(), player.getUUID());
            HALLUCINATION_EXPIRY.put(mob.getUUID(), level.getGameTime() + HALLUCINATION_LIFETIME);
            level.addFreshEntity(mob);
            mob.setTarget(player);
            return;
        }
    }

    private static void forget(ServerPlayer player, WoundData.MentalInjury injury) {
        RandomSource random = player.getRandom();
        if (random.nextFloat() >= 0.2f + injury.severity().ordinal() * 0.15f) return;
        Inventory inventory = player.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack stack = inventory.items.get(i);
            if (!stack.isEmpty() && !ForgottenItems.isForgotten(stack)) slots.add(i);
        }
        if (slots.isEmpty()) return;
        ForgottenItems.forget(inventory.items.get(slots.get(random.nextInt(slots.size()))));
        inventory.setChanged();
    }

    private static void remember(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        boolean changed = false;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (ForgottenItems.isForgotten(stack)) {
                ForgottenItems.uncover(stack);
                changed = true;
            }
        }
        if (changed) inventory.setChanged();
    }

    private static void insomnia(ServerPlayer player, WoundData.MentalInjury injury) {
        int awake = player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        if (awake < SLEEPLESS_TICKS) return;
        MentalHealth.damage(player, 0.01f * (injury.severity().ordinal() + 1));
        whisper(player, Component.translatable("lotm.mental.insomnia.exhausted"));
    }

    private static boolean carries(ServerPlayer player, Item item) {
        for (ItemStack stack : player.getInventory().items) if (stack.is(item)) return true;
        for (ItemStack stack : player.getInventory().offhand) if (stack.is(item)) return true;
        return false;
    }

    private static void mania(ServerPlayer player, WoundData.MentalInjury injury) {
        long now = player.level().getGameTime();
        Desire desire = DESIRES.get(player.getUUID());
        if (desire != null) {
            if (carries(player, desire.item())) {
                DESIRES.remove(player.getUUID());
                whisper(player, Component.translatable("lotm.mental.mania.satisfied", desire.item().getDescription()));
            }
            else if (now >= desire.deadline()) {
                DESIRES.remove(player.getUUID());
                MentalHealth.damage(player, 0.02f * (injury.severity().ordinal() + 1));
                whisper(player, Component.translatable("lotm.mental.mania.failed", desire.item().getDescription(), desire.holderName()));
            }
            return;
        }
        RandomSource random = player.getRandom();
        if (player.tickCount % 200 != 0 || random.nextFloat() >= 0.15f * (injury.severity().ordinal() + 1)) return;
        List<ServerPlayer> nearby = player.serverLevel().getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(MANIA_RANGE), other -> other != player && !other.isSpectator());
        if (nearby.isEmpty()) return;
        ServerPlayer holder = nearby.get(random.nextInt(nearby.size()));
        List<Item> items = new ArrayList<>();
        for (ItemStack stack : holder.getInventory().items) if (!stack.isEmpty() && !carries(player, stack.getItem())) items.add(stack.getItem());
        if (items.isEmpty()) return;
        Item item = items.get(random.nextInt(items.size()));
        DESIRES.put(player.getUUID(), new Desire(holder.getUUID(), holder.getGameProfile().getName(), item, now + MANIA_TIME));
        whisper(player, Component.translatable("lotm.mental.mania.desire", item.getDescription(), holder.getGameProfile().getName()));
    }

    @SubscribeEvent
    public static void onBed(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof BedBlock)) return;
        if (!Wounds.enabled(event.getLevel()) || illness(Wounds.get(event.getEntity()), MentalInjuryType.INSOMNIA) == null) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof ServerPlayer player) AbilityUtil.sendActionBar(player, Component.translatable("lotm.mental.insomnia.bed").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    private static void vanish(Entity entity) {
        if (entity.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.SMOKE, entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(), 12, 0.2, 0.4, 0.2, 0.01);
        HALLUCINATIONS.remove(entity.getUUID());
        HALLUCINATION_EXPIRY.remove(entity.getUUID());
        entity.discard();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (HALLUCINATIONS.containsKey(event.getEntity().getUUID())) {
            event.setCanceled(true);
            vanish(event.getEntity());
            return;
        }
        Entity attacker = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        if ((attacker != null && HALLUCINATIONS.containsKey(attacker.getUUID())) || (direct != null && hallucinationOwner(direct) != null)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();
        if (entity.getPersistentData().getBoolean(HALLUCINATION_TAG) && !HALLUCINATIONS.containsKey(entity.getUUID())) {
            event.setCanceled(true);
            return;
        }
        if (entity instanceof Projectile projectile && projectile.getOwner() != null && HALLUCINATIONS.containsKey(projectile.getOwner().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        UUID owner = HALLUCINATIONS.get(event.getEntity().getUUID());
        if (owner == null) return;
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target != null && !owner.equals(target.getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide() || entity.tickCount % 20 != 0) return;
        UUID owner = HALLUCINATIONS.get(entity.getUUID());
        if (owner == null) return;
        Long expiry = HALLUCINATION_EXPIRY.get(entity.getUUID());
        ServerPlayer player = entity.getServer() == null ? null : entity.getServer().getPlayerList().getPlayer(owner);
        if (player == null || player.level() != entity.level() || (expiry != null && entity.level().getGameTime() >= expiry) || player.distanceToSqr(entity) > 48 * 48) {
            vanish(entity);
            return;
        }
        if (entity instanceof Mob mob && mob.getTarget() != player) mob.setTarget(player);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (HALLUCINATIONS.containsKey(event.getEntity().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStartEating(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getItem().getFoodProperties(player) == null) return;
        if (!Wounds.enabled(player.level()) || player.isCreative()) return;
        WoundData.MentalInjury depression = illness(Wounds.get(player), MentalInjuryType.DEPRESSION);
        if (depression == null || player.getRandom().nextFloat() >= 0.15f + depression.severity().ordinal() * 0.1f) return;
        REFUSED_MEALS.add(player.getUUID());
    }

    @SubscribeEvent
    public static void onEating(LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !REFUSED_MEALS.contains(player.getUUID())) return;
        if (event.getDuration() > event.getItem().getUseDuration(player) / 2) return;
        REFUSED_MEALS.remove(player.getUUID());
        player.stopUsingItem();
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.mental.depression.no_appetite").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    @SubscribeEvent
    public static void onStopEating(LivingEntityUseItemEvent.Stop event) {
        REFUSED_MEALS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getServer() == null) return;
        for (UUID ally : PendingAllyRemovalComponent.get(player.getServer()).take(player.getUUID())) AllyUtil.removeAllyOneWay(player, ally);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        REFUSED_MEALS.remove(event.getEntity().getUUID());
        DESIRES.remove(event.getEntity().getUUID());
    }
}
