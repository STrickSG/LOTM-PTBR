package de.jakob.lotm.beyonders.abilities.paragon.handler;

import net.minecraft.world.phys.AABB;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.NoteBlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class MythicalArt {
    public static final String DOORS = "doors";
    public static final List<String> EMOTIONS = List.of("awe", "calm", "anger", "fascination", "disgust");
    private static final String EMOTION_TAG = "lotm_art_emotion";
    private static final String CREATOR_TAG = "lotm_art_creator";
    private static final double RADIUS = 12;
    private static final double TRIGGER_RANGE = 6;
    private static final int CONTINUOUS_TICKS = 40;
    private static final int NOTE_TICKS = 200;
    private static final int DOOR_COOLDOWN = 60;

    private record Pending(String emotion, String creator, long time, Vec3 at) {
    }

    private static final Map<UUID, Pending> PLACING = new HashMap<>();
    private static final List<Pending> BROKEN = new ArrayList<>();
    private static final Map<UUID, Painting> ACTIVE = new HashMap<>();
    private static final Map<UUID, Long> DOOR_USED = new HashMap<>();

    private MythicalArt() {
    }

    public static boolean canCarry(ItemStack stack) {
        return stack.is(Items.PAINTING) || stack.is(Items.NOTE_BLOCK) || stack.has(DataComponents.JUKEBOX_PLAYABLE);
    }

    public static List<String> emotionsFor(ItemStack stack) {
        List<String> emotions = new ArrayList<>(EMOTIONS);
        if (stack.is(Items.PAINTING)) emotions.add(DOORS);
        return emotions;
    }

    public static ItemStack imbue(ItemStack stack, String emotion, UUID creator) {
        stack.set(ModDataComponents.MYTHICAL_EMOTION, emotion);
        stack.set(ModDataComponents.MYTHICAL_CREATOR, creator.toString());
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("lotm.mythical.art.emotion", Component.translatable("lotm.mythical.art." + emotion)).withStyle(ChatFormatting.LIGHT_PURPLE),
                Component.translatable("lotm.mythical.art." + emotion + ".description").withStyle(ChatFormatting.GRAY))));
        return stack;
    }

    private static ItemStack copyInto(ItemStack stack, String emotion, String creator) {
        try {
            return imbue(stack, emotion, UUID.fromString(creator));
        } catch (IllegalArgumentException e) {
            return stack;
        }
    }

    private static boolean friendly(MinecraftServer server, String creator, LivingEntity target) {
        if (target.getUUID().toString().equals(creator)) return true;
        try {
            ServerPlayer owner = server.getPlayerList().getPlayer(UUID.fromString(creator));
            return owner != null && AllyUtil.areAllies(owner, target);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static void apply(ServerLevel level, Vec3 center, String emotion, String creator, int ticks) {
        ParticleOptions particle = switch (emotion) {
            case "awe" -> ParticleTypes.END_ROD;
            case "calm" -> ParticleTypes.HEART;
            case "anger" -> ParticleTypes.ANGRY_VILLAGER;
            case "fascination" -> ParticleTypes.ENCHANT;
            default -> ParticleTypes.SNEEZE;
        };
        level.sendParticles(particle, center.x, center.y, center.z, 6, 1.5, 1, 1.5, 0.02);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS),
                living -> living.isAlive() && living.position().distanceTo(center) <= RADIUS)) {
            boolean ally = friendly(level.getServer(), creator, target);
            switch (emotion) {
                case "awe" -> {
                    if (ally) continue;
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1, false, false, true));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 1, false, false, true));
                    if (target instanceof Mob mob && mob.getTarget() != null && friendly(level.getServer(), creator, mob.getTarget())) mob.setTarget(null);
                }
                case "calm" -> {
                    target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, ticks, 0, false, false, true));
                    if (target instanceof Mob mob && target instanceof Enemy) mob.setTarget(null);
                }
                case "anger" -> {
                    target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, 1, false, false, true));
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 0, false, false, true));
                }
                case "fascination" -> {
                    if (ally) continue;
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2, false, false, true));
                    target.lookAt(EntityAnchorArgument.Anchor.EYES, center);
                    if (target instanceof Mob mob) {
                        mob.setTarget(null);
                        mob.getNavigation().moveTo(center.x, center.y, center.z, 0.8);
                    }
                }
                case "disgust" -> {
                    if (ally) continue;
                    target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, Math.max(ticks, 100), 0, false, false, true));
                    target.addEffect(new MobEffectInstance(MobEffects.HUNGER, ticks, 1, false, false, true));
                    Vec3 away = target.position().subtract(center).multiply(1, 0, 1);
                    if (away.lengthSqr() > 0.01) {
                        target.push(away.normalize().x * 0.25, 0.05, away.normalize().z * 0.25);
                        target.hurtMarked = true;
                    }
                }
                default -> {
                }
            }
        }
    }

    private static Pending art(ItemStack stack, long time, Vec3 at) {
        String emotion = stack.get(ModDataComponents.MYTHICAL_EMOTION);
        String creator = stack.get(ModDataComponents.MYTHICAL_CREATOR);
        return emotion == null || creator == null ? null : new Pending(emotion, creator, time, at);
    }

    private static String dimension(Level level) {
        return level.dimension().location().toString();
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) return;
        ItemStack stack = event.getItemStack();
        Pending pending = art(stack, event.getLevel().getGameTime(), event.getHitVec().getLocation());
        if (pending == null) return;
        if (stack.is(Items.PAINTING)) {
            PLACING.put(event.getEntity().getUUID(), pending);
            return;
        }
        if (stack.has(DataComponents.JUKEBOX_PLAYABLE) && event.getLevel().getBlockState(event.getPos()).is(Blocks.JUKEBOX)
                && event.getLevel() instanceof ServerLevel level) {
            MythicalArtData data = MythicalArtData.get(level.getServer());
            MythicalArtData.Art entry = new MythicalArtData.Art(dimension(level), event.getPos(), pending.emotion(), pending.creator(), 0);
            data.jukeboxes.put(entry.key(), entry);
            data.setDirty();
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Player player)) return;
        if (!event.getPlacedBlock().is(Blocks.NOTE_BLOCK)) return;
        ItemStack stack = player.getMainHandItem().is(Items.NOTE_BLOCK) ? player.getMainHandItem() : player.getOffhandItem();
        Pending pending = art(stack, 0, Vec3.ZERO);
        if (pending == null) return;
        MythicalArtData data = MythicalArtData.get(level.getServer());
        MythicalArtData.Art entry = new MythicalArtData.Art(dimension(level), event.getPos(), pending.emotion(), pending.creator(), 0);
        data.noteBlocks.put(entry.key(), entry);
        data.setDirty();
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        ServerLevel level = event.getLevel();
        MythicalArtData data = MythicalArtData.get(level.getServer());
        String key = dimension(level) + "|" + event.getPos().asLong();
        MythicalArtData.Art entry = data.noteBlocks.remove(key);
        if (entry == null) return;
        data.setDirty();
        for (ItemEntity drop : event.getDrops()) {
            if (drop.getItem().is(Items.NOTE_BLOCK)) {
                drop.setItem(copyInto(drop.getItem().copyWithCount(1), entry.emotion(), entry.creator()));
                break;
            }
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !event.getPlayer().isCreative()) return;
        MythicalArtData data = MythicalArtData.get(level.getServer());
        if (data.noteBlocks.remove(dimension(level) + "|" + event.getPos().asLong()) != null) data.setDirty();
    }

    @SubscribeEvent
    public static void onNote(NoteBlockEvent.Play event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        MythicalArtData.Art entry = MythicalArtData.get(level.getServer()).noteBlocks.get(dimension(level) + "|" + event.getPos().asLong());
        if (entry == null) return;
        apply(level, event.getPos().getCenter(), entry.emotion(), entry.creator(), NOTE_TICKS);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity entity = event.getEntity();
        if (entity instanceof Painting painting) {
            if (!event.loadedFromDisk() && !painting.getPersistentData().contains(EMOTION_TAG)) {
                Iterator<Map.Entry<UUID, Pending>> iterator = PLACING.entrySet().iterator();
                while (iterator.hasNext()) {
                    Pending pending = iterator.next().getValue();
                    if (level.getGameTime() - pending.time() > 1) {
                        iterator.remove();
                        continue;
                    }
                    if (pending.at().distanceTo(painting.position()) > 3) continue;
                    painting.getPersistentData().putString(EMOTION_TAG, pending.emotion());
                    painting.getPersistentData().putString(CREATOR_TAG, pending.creator());
                    iterator.remove();
                    break;
                }
            }
            String emotion = painting.getPersistentData().getString(EMOTION_TAG);
            if (emotion.isEmpty()) return;
            ACTIVE.put(painting.getUUID(), painting);
            if (DOORS.equals(emotion)) {
                MythicalArtData data = MythicalArtData.get(level.getServer());
                data.doors.put(painting.getUUID(), new MythicalArtData.Art(dimension(level), painting.getPos(), emotion,
                        painting.getPersistentData().getString(CREATOR_TAG), painting.getDirection().get3DDataValue()));
                data.setDirty();
            }
            return;
        }
        if (entity instanceof ItemEntity item && item.getItem().is(Items.PAINTING) && !event.loadedFromDisk()) {
            Iterator<Pending> iterator = BROKEN.iterator();
            while (iterator.hasNext()) {
                Pending broken = iterator.next();
                if (level.getGameTime() - broken.time() > 1) {
                    iterator.remove();
                    continue;
                }
                if (broken.at().distanceTo(item.position()) > 2) continue;
                item.setItem(copyInto(item.getItem().copyWithCount(1), broken.emotion(), broken.creator()));
                iterator.remove();
                break;
            }
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Painting painting)) return;
        if (ACTIVE.remove(painting.getUUID()) == null) return;
        if (painting.getRemovalReason() != Entity.RemovalReason.KILLED) return;
        String emotion = painting.getPersistentData().getString(EMOTION_TAG);
        BROKEN.add(new Pending(emotion, painting.getPersistentData().getString(CREATOR_TAG), level.getGameTime(), painting.position()));
        MythicalArtData data = MythicalArtData.get(level.getServer());
        if (data.doors.remove(painting.getUUID()) != null) data.setDirty();
    }

    private static void door(ServerLevel level, Painting painting) {
        MythicalArtData data = MythicalArtData.get(level.getServer());
        String creator = painting.getPersistentData().getString(CREATOR_TAG);
        List<UUID> chain = new ArrayList<>();
        for (Map.Entry<UUID, MythicalArtData.Art> entry : data.doors.entrySet()) {
            if (entry.getValue().creator().equals(creator)) chain.add(entry.getKey());
        }
        if (chain.size() < 2) return;
        int index = chain.indexOf(painting.getUUID());
        if (index < 0) return;
        MythicalArtData.Art destination = data.doors.get(chain.get((index + 1) % chain.size()));
        ServerLevel target = level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(destination.dimension())));
        if (target == null) return;
        Direction facing = Direction.from3DDataValue(destination.facing());
        Vec3 exit = Vec3.atBottomCenterOf(destination.pos().relative(facing));
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, painting.getBoundingBox().inflate(0.4))) {
            long now = level.getGameTime();
            if (now - DOOR_USED.getOrDefault(player.getUUID(), -DOOR_COOLDOWN * 2L) < DOOR_COOLDOWN) continue;
            if (!friendly(level.getServer(), creator, player)) continue;
            DOOR_USED.put(player.getUUID(), now);
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.3f);
            player.teleportTo(target, exit.x, exit.y, exit.z, facing.toYRot(), player.getXRot());
            target.playSound(null, BlockPos.containing(exit), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.3f);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        long tick = server.overworld().getGameTime();
        for (Painting painting : new ArrayList<>(ACTIVE.values())) {
            if (painting.isRemoved() || !(painting.level() instanceof ServerLevel level)) continue;
            String emotion = painting.getPersistentData().getString(EMOTION_TAG);
            if (DOORS.equals(emotion)) {
                door(level, painting);
                continue;
            }
            if (tick % 20 != 0) continue;
            if (level.getEntitiesOfClass(Player.class, painting.getBoundingBox().inflate(TRIGGER_RANGE), player -> !player.isSpectator()).isEmpty()) continue;
            apply(level, painting.position(), emotion, painting.getPersistentData().getString(CREATOR_TAG), CONTINUOUS_TICKS);
        }
        if (tick % 20 != 0) return;
        MythicalArtData data = MythicalArtData.get(server);
        Iterator<MythicalArtData.Art> boxes = data.jukeboxes.values().iterator();
        while (boxes.hasNext()) {
            MythicalArtData.Art entry = boxes.next();
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(entry.dimension())));
            if (level == null || !level.isLoaded(entry.pos())) continue;
            if (!(level.getBlockEntity(entry.pos()) instanceof JukeboxBlockEntity jukebox)) {
                boxes.remove();
                data.setDirty();
                continue;
            }
            ItemStack disc = jukebox.getTheItem();
            if (!entry.emotion().equals(disc.get(ModDataComponents.MYTHICAL_EMOTION))) {
                if (disc.isEmpty() || !disc.has(ModDataComponents.MYTHICAL_EMOTION)) {
                    boxes.remove();
                    data.setDirty();
                }
                continue;
            }
            if (jukebox.getSongPlayer().isPlaying()) apply(level, entry.pos().getCenter(), entry.emotion(), entry.creator(), CONTINUOUS_TICKS);
        }
    }
}
