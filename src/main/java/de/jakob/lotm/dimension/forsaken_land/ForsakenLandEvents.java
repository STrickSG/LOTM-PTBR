package de.jakob.lotm.dimension.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ForsakenLandEvents {

    private ForsakenLandEvents() {}

    private static final Map<UUID, Integer> EXPOSURE = new HashMap<>();
    private static final String MOB_EXPOSURE_TAG = "lotmcraft_forsaken_darkness";

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!ForsakenLand.isIn(player.level())) {
            if (!EXPOSURE.isEmpty()) EXPOSURE.remove(player.getUUID());
            return;
        }
        if (ForsakenDarkness.isExempt(player) || !player.isAlive()) {
            EXPOSURE.remove(player.getUUID());
            return;
        }

        int sequence = BeyonderData.getSequence(player);
        if (sequence >= 0 && sequence <= 2) { // angels are beyond the reach of these remnant powers
            EXPOSURE.remove(player.getUUID());
            return;
        }

        int exposure = EXPOSURE.getOrDefault(player.getUUID(), 0);
        if (ForsakenDarkness.isLit(player)) {
            EXPOSURE.remove(player.getUUID());
            return;
        }
        exposure++;
        EXPOSURE.put(player.getUUID(), exposure);

        boolean darknessPathway = "darkness".equals(BeyonderData.getPathway(player));
        int grace = ForsakenDarkness.graceTicks(darknessPathway);
        ServerLevel level = player.serverLevel();

        if (exposure < grace) {
            if (exposure >= 30 && exposure % 20 == 10) {
                int seconds = Mth.ceil((grace - exposure) / 20f);
                actionBar(player, Component.translatable("lotmcraft.forsaken_land.darkness_warning", seconds)
                        .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            }
            if (exposure == grace - 20) {
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.0f, 0.6f);
            }
            return;
        }

        int over = exposure - grace;
        if (over % 10 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false, false));
            level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1.0, player.getZ(),
                    6, 0.4, 0.6, 0.4, 0.01);
        }

        if (over % 20 == 0) {
            float damage = Math.min(2.0f + over / 20f * 1.5f, 12.0f);
            if (sequence <= 4) damage *= 0.5f;
            if (darknessPathway) damage *= 0.5f;
            if (over == 0) {
                actionBar(player, Component.translatable("lotmcraft.forsaken_land.darkness_consumes")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
            }
            player.hurt(ModDamageTypes.source(level, ModDamageTypes.FORSAKEN_DARKNESS), damage);
        }

        if (over % 60 == 30) {
            degenerate(level, player, sequence);
        }
    }

    private static void degenerate(ServerLevel level, ServerPlayer player, int sequence) {
        RandomSource random = player.getRandom();
        List<Holder<MobEffect>> effects = List.of(MobEffects.HUNGER, MobEffects.WEAKNESS, MobEffects.CONFUSION,
                MobEffects.WITHER, MobEffects.MOVEMENT_SLOWDOWN);
        Holder<MobEffect> effect = effects.get(random.nextInt(effects.size()));
        player.addEffect(new MobEffectInstance(effect, 160, sequence <= 4 ? 0 : 1));
        level.playSound(null, player.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.HOSTILE, 0.6f, 0.5f);

        if (random.nextInt(3) == 0) {
            int nearby = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(16),
                    m -> m.getType() == ModEntities.DEGENERATE.get()).size();
            if (nearby < 3) spawnFromDarkness(level, player, ModEntities.DEGENERATE.get());
        }
    }

    private static <T extends Mob> void spawnFromDarkness(ServerLevel level, ServerPlayer target, EntityType<T> type) {
        RandomSource random = target.getRandom();
        for (int attempt = 0; attempt < 8; attempt++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double dist = 7 + random.nextDouble() * 6;
            int x = Mth.floor(target.getX() + Mth.cos(angle) * dist);
            int z = Mth.floor(target.getZ() + Mth.sin(angle) * dist);
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(pos.getY() - target.getY()) > 8) continue;
            if (ForsakenDarkness.blockLight(level, pos) > ForsakenDarkness.SPAWN_DARKNESS) continue;
            if (!level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) continue;

            T mob = type.spawn(level, pos, MobSpawnType.EVENT);
            if (mob != null) {
                mob.setTarget(target);
                level.sendParticles(ParticleTypes.SQUID_INK, mob.getX(), mob.getY() + 1, mob.getZ(), 20, 0.4, 0.8, 0.4, 0.02);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        EXPOSURE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        EXPOSURE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living)) return;
        if (!(living.level() instanceof ServerLevel level) || !ForsakenLand.isIn(level)) return;

        if (living.getX() > ForsakenLand.FOG_BARRIER_X - 0.5) {
            repel(level, living);
        }

        if (living.tickCount % 10 != 0 || !living.isAlive()) return;
        if (!(living instanceof Animal) && !(living instanceof AbstractVillager)) return;

        CompoundTag data = living.getPersistentData();
        if (ForsakenDarkness.isLit(living)) {
            data.remove(MOB_EXPOSURE_TAG);
            return;
        }
        int exposure = data.getInt(MOB_EXPOSURE_TAG) + 10;
        if (exposure < ForsakenDarkness.GRACE_TICKS) {
            data.putInt(MOB_EXPOSURE_TAG, exposure);
            return;
        }
        data.remove(MOB_EXPOSURE_TAG);

        Mob mob = (Mob) living;
        EntityType<? extends Mob> into = living instanceof AbstractVillager
                ? ModEntities.DEGENERATE.get()
                : ModEntities.DEGENERATED_BEAST.get();
        Vec3 pos = mob.position();
        Mob converted = mob.convertTo(into, false);
        if (converted != null) {
            level.sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y + 0.6, pos.z, 25, 0.4, 0.5, 0.4, 0.02);
            level.playSound(null, converted.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.HOSTILE, 1.0f, 0.6f);
        }
    }

    private static void repel(ServerLevel level, LivingEntity living) {
        double limit = ForsakenLand.FOG_BARRIER_X - 0.5;
        if (living.getX() > ForsakenLand.FOG_BARRIER_X + 1.5) {
            double x = ForsakenLand.FOG_BARRIER_X - 2.5;
            int bx = Mth.floor(x), bz = Mth.floor(living.getZ());
            double y = Math.max(living.getY(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz));
            if (living instanceof ServerPlayer player) {
                player.teleportTo(level, x, y, living.getZ(), player.getYRot(), player.getXRot());
            } else {
                living.teleportTo(x, y, living.getZ());
            }
        } else {
            Vec3 motion = living.getDeltaMovement();
            double push = -0.35 - (living.getX() - limit) * 0.25;
            living.setDeltaMovement(Math.min(motion.x, push), motion.y, motion.z);
            living.hurtMarked = true;
        }
        if (living instanceof ServerPlayer player && player.tickCount % 20 == 0) {
            actionBar(player, Component.translatable("lotmcraft.forsaken_land.fog_barrier")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !ForsakenLand.isIn(level)) return;

        float day = ForsakenLand.dayFactor(level.getDayTime());
        float chance = Mth.lerp(day, 1f / 2400f, 1f / 500f);
        RandomSource random = level.getRandom();
        for (ServerPlayer player : level.players()) {
            if (random.nextFloat() >= chance) continue;
            float angle = random.nextFloat() * Mth.TWO_PI;
            double dist = 32 + random.nextDouble() * 80;
            int x = Mth.floor(player.getX() + Mth.cos(angle) * dist);
            int z = Mth.floor(player.getZ() + Mth.sin(angle) * dist);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            var court = de.jakob.lotm.dimension.forsaken_land.isle.court.ForsakenCourt.frame();
            if (court != null && court.distance(x, z) < 40) continue;
            strike(level, new BlockPos(x, y, z), true);
        }
    }

    private static final Pattern HIS_NAME = Pattern.compile("\\bleodero\\b", Pattern.CASE_INSENSITIVE);

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (!ForsakenLand.isIn(player.level())) return;
        if (!HIS_NAME.matcher(event.getRawText()).find()) return;
        LeoderoStorm.summon(player.serverLevel(), player);
    }

    private static void strike(ServerLevel level, BlockPos pos, boolean visualOnly) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(Vec3.atBottomCenterOf(pos));
        bolt.setVisualOnly(visualOnly);
        level.addFreshEntity(bolt);
    }

    private static void actionBar(ServerPlayer player, Component message) {
        player.connection.send(new ClientboundSetActionBarTextPacket(message));
    }

    public static boolean isBeingConsumed(Player player) {
        Integer exposure = EXPOSURE.get(player.getUUID());
        return exposure != null && exposure >= ForsakenDarkness.GRACE_TICKS;
    }
}
