package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.HorrorBonds;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class LivingArtifacts {
    public static final float LIVING_CHANCE = 0.2f;
    public static final int HIGH_MOOD = 50;
    public static final int LOW_MOOD = -50;
    private static final int HOSTILE_MOOD = -70;
    private static final int MURDEROUS_MOOD = -80;
    private static final int MAX_MOOD = 100;
    private static final int DESIRE_COUNT = 2;
    private static final int EVALUATE_INTERVAL = 1200;
    private static final long DESIRE_MEMORY = 20L * 60 * 5;
    private static final int FULFILLED_MOOD = 4;
    private static final int IGNORED_MOOD = -3;
    private static final float TRAVEL_GOAL = 200f;
    private static final float LOW_REFUSE_CHANCE = 0.4f;
    private static final float LOW_EXTRA_COST = 0.05f;
    private static final float SELF_CAST_CHANCE = 0.15f;
    private static final float MURDER_CHANCE = 0.1f;
    private static final float MURDER_DAMAGE = 6f;
    private static final float LEAVE_CHANCE = 0.05f;
    private static final float DANGER_HEALTH = 0.35f;
    private static final long DANGER_COOLDOWN = 600;
    private static final double CARRIER_DROP_RANGE = 6;
    private static final double CARRIER_TELEPORT_RANGE = 96;
    private static final double CARRIER_SPEED = 0.8;
    private static final int WANDER_REPEAT_TICKS = 2400;
    private static final String CARRIER = "lotm_artifact_carrier";
    private static final String CARRIER_FORMER = "lotm_artifact_former";

    public enum Mood {HIGH, NEUTRAL, LOW}

    private LivingArtifacts() {
    }

    private static List<String> pathwayDesires(String pathway) {
        return switch (pathway) {
            case "red_priest", "twilight_giant", "abyss" -> List.of("kill", "kill_monster");
            case "tyrant" -> List.of("kill", "water");
            case "justiciar", "sun" -> List.of("kill_monster", "sun");
            case "darkness", "death" -> List.of("night", "kill");
            case "door", "wheel_of_fortune", "fool" -> List.of("travel", "use");
            case "error", "black_emperor" -> List.of("trade");
            case "mother" -> List.of("breed");
            case "paragon", "hermit" -> List.of("craft");
            case "visionary", "demoness" -> List.of("chat", "kill");
            default -> List.of();
        };
    }

    public static void init(ItemStack stack, List<String> pathways, Random random) {
        Set<String> pool = new LinkedHashSet<>();
        for (String pathway : pathways) pool.addAll(pathwayDesires(pathway));
        pool.add("use");
        pool.add("hold");
        List<String> options = new ArrayList<>(pool);
        ListTag desires = new ListTag();
        for (int i = 0; i < DESIRE_COUNT && !options.isEmpty(); i++) desires.add(StringTag.valueOf(options.remove(random.nextInt(options.size()))));
        CompoundTag tag = new CompoundTag();
        tag.put("desires", desires);
        tag.putInt("mood", 0);
        stack.set(ModDataComponents.LIVING_ARTIFACT, tag);
    }

    public static boolean isLiving(ItemStack stack) {
        return stack.has(ModDataComponents.LIVING_ARTIFACT);
    }

    private static CompoundTag tag(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.LIVING_ARTIFACT, new CompoundTag());
    }

    private static void update(ItemStack stack, Consumer<CompoundTag> change) {
        CompoundTag tag = tag(stack).copy();
        change.accept(tag);
        stack.set(ModDataComponents.LIVING_ARTIFACT, tag);
    }

    public static int mood(ItemStack stack) {
        return tag(stack).getInt("mood");
    }

    public static Mood moodLevel(ItemStack stack) {
        if (!isLiving(stack)) return Mood.NEUTRAL;
        int mood = mood(stack);
        return mood >= HIGH_MOOD ? Mood.HIGH : mood <= LOW_MOOD ? Mood.LOW : Mood.NEUTRAL;
    }

    public static List<String> desires(ItemStack stack) {
        List<String> desires = new ArrayList<>();
        for (Tag entry : tag(stack).getList("desires", Tag.TAG_STRING)) desires.add(entry.getAsString());
        return desires;
    }

    private static void addMood(ItemStack stack, int delta) {
        update(stack, tag -> tag.putInt("mood", Math.max(-MAX_MOOD, Math.min(MAX_MOOD, tag.getInt("mood") + delta))));
    }

    private static void fulfill(ItemStack stack, String desire, long now) {
        if (!isLiving(stack) || !desires(stack).contains(desire)) return;
        update(stack, tag -> tag.putLong("fulfilled_" + desire, now));
    }

    private static void fulfillAll(Player player, String desire) {
        Inventory inventory = player.getInventory();
        long now = player.level().getGameTime();
        for (int i = 0; i < inventory.getContainerSize(); i++) fulfill(inventory.getItem(i), desire, now);
    }

    public static boolean blocksNegatives(ItemStack stack) {
        return moodLevel(stack) == Mood.HIGH || HorrorBonds.calmed(stack);
    }

    public static boolean freeCast(ItemStack stack) {
        return moodLevel(stack) == Mood.HIGH;
    }

    public static boolean refusesNow(Player player, ItemStack stack) {
        if (moodLevel(stack) != Mood.LOW || player.getRandom().nextFloat() >= LOW_REFUSE_CHANCE) return false;
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.living_artifact.refuses").withStyle(ChatFormatting.DARK_RED));
        return true;
    }

    public static void onUsed(Player player, ItemStack stack) {
        if (!isLiving(stack)) return;
        fulfill(stack, "use", player.level().getGameTime());
        if (moodLevel(stack) == Mood.LOW && !player.isCreative() && player instanceof ServerPlayer serverPlayer) {
            BeyonderData.reduceSpirituality(player, BeyonderData.getMaxSpirituality(serverPlayer) * LOW_EXTRA_COST);
        }
    }

    private static void castOn(ServerPlayer player, ItemStack stack) {
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null || data.abilities().isEmpty()) return;
        Ability ability = data.abilities().get(player.getRandom().nextInt(data.abilities().size()));
        AbilityUtil.setArtifactScaling(player, data.pathway(), data.sequence());
        ability.useAbility(player.serverLevel(), player, false, false, false, false);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        boolean evaluate = player.tickCount % EVALUATE_INTERVAL == 0;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!isLiving(stack)) continue;
            CompoundTag current = tag(stack);
            if (!current.hasUUID("owner") || !current.getUUID("owner").equals(player.getUUID())) {
                update(stack, tag -> {
                    tag.putUUID("owner", player.getUUID());
                    tag.putInt("mood", 0);
                    tag.remove("wandering");
                    tag.putLong("pos", player.blockPosition().asLong());
                    tag.putFloat("travel", 0f);
                });
            }
            List<String> desires = desires(stack);
            boolean held = slot == inventory.selected || slot == Inventory.SLOT_OFFHAND;
            if (desires.contains("hold") && held) fulfill(stack, "hold", now);
            if (desires.contains("night") && (level.isNight() || level.getMaxLocalRawBrightness(player.blockPosition()) < 5)) fulfill(stack, "night", now);
            if (desires.contains("sun") && level.isDay() && level.canSeeSky(player.blockPosition())) fulfill(stack, "sun", now);
            if (desires.contains("water") && player.isInWaterOrRain()) fulfill(stack, "water", now);
            if (desires.contains("travel")) {
                Vec3 last = Vec3.atCenterOf(BlockPos.of(tag(stack).getLong("pos")));
                float travelled = (float) last.distanceTo(player.position());
                update(stack, tag -> {
                    tag.putLong("pos", player.blockPosition().asLong());
                    tag.putFloat("travel", tag.getFloat("travel") + Math.min(travelled, 40f));
                });
                if (tag(stack).getFloat("travel") >= TRAVEL_GOAL) {
                    fulfill(stack, "travel", now);
                    update(stack, tag -> tag.putFloat("travel", 0f));
                }
            }
            if (!evaluate) continue;
            int delta = 0;
            for (String desire : desires) {
                long fulfilled = tag(stack).getLong("fulfilled_" + desire);
                delta += fulfilled > 0 && now - fulfilled <= DESIRE_MEMORY ? FULFILLED_MOOD : IGNORED_MOOD;
            }
            addMood(stack, delta);
            int mood = mood(stack);
            if (mood <= LOW_MOOD && player.getRandom().nextFloat() < SELF_CAST_CHANCE) {
                castOn(player, stack);
                AbilityUtil.sendActionBar(player, Component.translatable("lotm.living_artifact.self_cast").withStyle(ChatFormatting.DARK_RED));
            }
            if (mood <= MURDEROUS_MOOD && player.getRandom().nextFloat() < MURDER_CHANCE) {
                player.hurt(player.damageSources().magic(), MURDER_DAMAGE);
                AbilityUtil.sendActionBar(player, Component.translatable("lotm.living_artifact.murder").withStyle(ChatFormatting.DARK_RED));
            }
            if (mood <= HOSTILE_MOOD && player.getRandom().nextFloat() < LEAVE_CHANCE) {
                ItemStack artifact = stack.copy();
                inventory.setItem(slot, ItemStack.EMPTY);
                spawnCarrier(level, player.position(), artifact, player.getUUID());
                AbilityUtil.sendActionBar(player, Component.translatable("lotm.living_artifact.left").withStyle(ChatFormatting.DARK_RED));
            }
        }
    }

    private static void spawnCarrier(ServerLevel level, Vec3 at, ItemStack artifact, UUID former) {
        Allay allay = EntityType.ALLAY.create(level);
        if (allay == null) return;
        allay.moveTo(at.x, at.y + 1, at.z);
        allay.setInvisible(true);
        allay.setInvulnerable(true);
        allay.setNoAi(true);
        allay.setNoGravity(true);
        allay.setSilent(true);
        allay.setPersistenceRequired();
        allay.setItemInHand(InteractionHand.MAIN_HAND, artifact);
        allay.getPersistentData().putBoolean(CARRIER, true);
        allay.getPersistentData().putUUID(CARRIER_FORMER, former);
        level.addFreshEntity(allay);
    }

    @SubscribeEvent
    public static void onCarrierTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Allay allay) || !(allay.level() instanceof ServerLevel level) || !allay.getPersistentData().getBoolean(CARRIER)) return;
        if (allay.tickCount % 5 != 0) return;
        ItemStack artifact = allay.getMainHandItem();
        if (artifact.isEmpty()) {
            allay.discard();
            return;
        }
        UUID former = allay.getPersistentData().hasUUID(CARRIER_FORMER) ? allay.getPersistentData().getUUID(CARRIER_FORMER) : null;
        ServerPlayer target = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.getUUID().equals(former)) continue;
            double distance = player.distanceToSqr(allay);
            if (distance < best) {
                best = distance;
                target = player;
            }
        }
        if (target == null) {
            allay.setPos(allay.position().add((level.random.nextDouble() - 0.5) * CARRIER_SPEED, 0, (level.random.nextDouble() - 0.5) * CARRIER_SPEED));
            return;
        }
        double distance = Math.sqrt(best);
        if (distance <= CARRIER_DROP_RANGE) {
            ItemStack dropped = artifact.copy();
            update(dropped, tag -> tag.putLong("wandering", level.getGameTime()));
            ItemEntity item = new ItemEntity(level, allay.getX(), allay.getY(), allay.getZ(), dropped);
            level.addFreshEntity(item);
            level.sendParticles(ParticleTypes.SCULK_SOUL, allay.getX(), allay.getY(), allay.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
            allay.discard();
            return;
        }
        if (distance > CARRIER_TELEPORT_RANGE) {
            Vec3 near = target.position().add((level.random.nextDouble() - 0.5) * 48, 4, (level.random.nextDouble() - 0.5) * 48);
            allay.teleportTo(near.x, near.y, near.z);
            return;
        }
        Vec3 direction = target.getEyePosition().subtract(allay.position()).normalize().scale(CARRIER_SPEED);
        allay.setPos(allay.position().add(direction));
    }

    public static void tickWandering(ItemEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || !isLiving(entity.getItem())) return;
        CompoundTag tag = tag(entity.getItem());
        if (!tag.contains("wandering") || level.getGameTime() - tag.getLong("wandering") < WANDER_REPEAT_TICKS) return;
        ItemStack artifact = entity.getItem().copy();
        UUID former = tag.hasUUID("owner") ? tag.getUUID("owner") : UUID.randomUUID();
        spawnCarrier(level, entity.position(), artifact, former);
        entity.discard();
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        fulfillAll(player, "kill");
        if (event.getEntity() instanceof Enemy) fulfillAll(player, "kill_monster");
    }

    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent event) {
        fulfillAll(event.getEntity(), "trade");
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (!event.getEntity().level().isClientSide()) fulfillAll(event.getEntity(), "craft");
    }

    @SubscribeEvent
    public static void onBreed(BabyEntitySpawnEvent event) {
        if (event.getCausedByPlayer() != null && !event.getCausedByPlayer().level().isClientSide()) fulfillAll(event.getCausedByPlayer(), "breed");
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        fulfillAll(event.getPlayer(), "chat");
    }

    @SubscribeEvent
    public static void onDanger(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getHealth() > player.getMaxHealth() * DANGER_HEALTH) return;
        long now = player.level().getGameTime();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (moodLevel(stack) != Mood.HIGH || now - tag(stack).getLong("danger") < DANGER_COOLDOWN) continue;
            update(stack, tag -> tag.putLong("danger", now));
            SealedArtifactItem.activate(player.serverLevel(), player, stack);
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.living_artifact.protects").withStyle(ChatFormatting.GOLD));
            return;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        List<ItemStack> returning = new ArrayList<>(player.getData(ModAttachments.RETURNING_ARTIFACTS));
        event.getDrops().removeIf(drop -> {
            if (moodLevel(drop.getItem()) != Mood.HIGH) return false;
            returning.add(drop.getItem().copy());
            return true;
        });
        player.setData(ModAttachments.RETURNING_ARTIFACTS, returning);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        List<ItemStack> returning = player.getData(ModAttachments.RETURNING_ARTIFACTS);
        if (returning.isEmpty()) return;
        for (ItemStack artifact : returning) {
            if (!player.getInventory().add(artifact.copy())) player.drop(artifact.copy(), false);
        }
        player.setData(ModAttachments.RETURNING_ARTIFACTS, List.of());
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.2f);
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.living_artifact.returned").withStyle(ChatFormatting.GOLD));
    }
}
