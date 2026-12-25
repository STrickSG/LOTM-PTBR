package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.events.custom.LuckSetEvent;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.CancelPhotonBlockEffectPacket;
import de.jakob.lotm.network.packets.toClient.OpenLightConeWorldPacket;
import de.jakob.lotm.network.packets.toClient.PlayCancellablePhotonBlockEffectPacket;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.network.packets.toClient.PlayPhotonEntityEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Random;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class LightConeWorldAbility extends Ability {
    public static final int RADIUS = 100;
    public static final int FACES = 6;
    public static final int MAX_WEIGHT = 10;
    public static final int RANDOM_FACE = 0;
    private static final int HEIGHT = 28;
    private static final int VERTICAL = 64;
    private static final int DURATION = 20 * 120;
    private static final int LOCKOUT = 20 * 300;
    private static final int BIG_INTERVAL = 60;
    private static final int SMALL_INTERVAL = 400;
    private static final int SETTLE = 40;
    private static final int HEAVY_COOLDOWN = 300;
    private static final int FX_RANGE = 192;
    private static final double BIG_SCALE = 7.0;
    private static final double SMALL_SCALE = 0.6;
    private static final String SETTINGS = "lotm_light_cone";
    private static final String[] LIGHT_EVENTS = {"trip", "debuff", "misfire", "seal", "stray", "lightning", "sink", "gaze", "aggro"};
    private static final Set<String> HEAVY = Set.of("calamity", "pit", "hunter", "death");
    private static final float MISSED_EVENT_DAMAGE = 0.1f;
    private static final int INVULNERABLE_TICKS = 100;
    private static final Map<UUID, Kingdom> kingdoms = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> invulnerable = new ConcurrentHashMap<>();
    private static final Map<UUID, SmallDie> dice = new ConcurrentHashMap<>();
    private static final float BIG_EVENT_SHARE = 0.5f;
    private static final float SMALL_EVENT_SHARE = 0.3f;
    private static final int SEVERAL_DISASTERS = 3;
    private static final float MEDIUM_MISFIRE = 0.4f;
    private static final float MISFIRE_DAMAGE = 0.1f;
    private static final int ECHO_DELAY = 4;
    private static final int EVENTS_PER_TICK = 2;
    private static boolean echoing;
    private static boolean applying;

    public LightConeWorldAbility(String id) {
        super(id, 2f);
        canBeCopied = false;
        canBeReplicated = false;
        cannotBeStolen = true;
        canBeUsedByNPC = false;
        canBeImitated = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 30000;
    }

    @Override
    protected boolean shouldConsumeSpirituality(LivingEntity entity) {
        return !entity.isShiftKeyDown() && !kingdoms.containsKey(entity.getUUID()) && lockoutLeft(entity) <= 0;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)) return;
        if (player.isShiftKeyDown()) {
            openMenu(player);
            return;
        }
        Kingdom active = kingdoms.get(player.getUUID());
        if (active != null) {
            end(server.getServer(), active);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.light_cone_world.dismissed").withColor(0xFFc0f6fc));
            return;
        }
        long left = lockoutLeft(player);
        if (left > 0) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.light_cone_world.recovering", (left + 19) / 20).withColor(0xFFc0f6fc));
            return;
        }
        manifest(server, player);
    }

    private static void manifest(ServerLevel level, ServerPlayer owner) {
        Kingdom kingdom = new Kingdom(owner.getUUID(), level.dimension(), owner.position());
        kingdoms.put(owner.getUUID(), kingdom);
        showWorld(level, kingdom);
        level.playSound(null, kingdom.pos, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 4f, 0.6f);
        level.playSound(null, kingdom.pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 4f, 0.5f);
        AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.light_cone_world.manifested").withColor(0xFFc0f6fc));
    }

    public static void openMenu(ServerPlayer player) {
        Settings settings = settings(player);
        Kingdom active = kingdoms.get(player.getUUID());
        int left = active != null ? Math.max(0, DURATION - active.age) / 20 : 0;
        PacketHandler.sendToPlayer(player, new OpenLightConeWorldPacket(settings.face, settings.enemy, settings.ally, active != null, left, (int) ((lockoutLeft(player) + 19) / 20)));
    }

    public static void saveSettings(ServerPlayer player, int face, int[] enemy, int[] ally) {
        if (!BeyonderData.isBeyonder(player) || !"wheel_of_fortune".equals(BeyonderData.getPathway(player))) return;
        if (BeyonderData.getSequence(player) > 0) return;
        Settings settings = new Settings(Mth.clamp(face, RANDOM_FACE, FACES), clean(enemy), clean(ally));
        CompoundTag tag = new CompoundTag();
        tag.putInt("face", settings.face);
        tag.putIntArray("enemy", settings.enemy);
        tag.putIntArray("ally", settings.ally);
        player.getPersistentData().put(SETTINGS, tag);
    }

    private static int[] clean(int[] weights) {
        int[] out = new int[FACES];
        int total = 0;
        for (int i = 0; i < FACES; i++) {
            out[i] = weights != null && i < weights.length ? Mth.clamp(weights[i], 0, MAX_WEIGHT) : 1;
            total += out[i];
        }
        if (total == 0) java.util.Arrays.fill(out, 1);
        return out;
    }

    private static Settings settings(LivingEntity owner) {
        CompoundTag tag = owner.getPersistentData().getCompound(SETTINGS);
        int face = tag.contains("face") ? Mth.clamp(tag.getInt("face"), RANDOM_FACE, FACES) : RANDOM_FACE;
        int[] enemy = tag.contains("enemy") ? clean(tag.getIntArray("enemy")) : clean(null);
        int[] ally = tag.contains("ally") ? clean(tag.getIntArray("ally")) : clean(null);
        return new Settings(face, enemy, ally);
    }

    private static long lockoutLeft(LivingEntity entity) {
        long until = entity.getPersistentData().getCompound(SETTINGS).getLong("ready");
        return Math.max(0, until - entity.level().getGameTime());
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (kingdoms.isEmpty()) return;
        MinecraftServer server = event.getServer();
        for (Kingdom kingdom : new ArrayList<>(kingdoms.values())) {
            ServerLevel level = server.getLevel(kingdom.dimension);
            ServerPlayer owner = server.getPlayerList().getPlayer(kingdom.owner);
            if (level == null || owner == null || !owner.isAlive() || kingdom.age >= DURATION) {
                end(server, kingdom);
                continue;
            }
            tick(level, owner, kingdom);
        }
    }

    @SubscribeEvent
    public static void onLuckSet(LuckSetEvent event) {
        if (applying || kingdoms.isEmpty()) return;
        LivingEntity target = event.getTargetEntity();
        if (target == null) return;
        for (Kingdom kingdom : kingdoms.values()) {
            if (!kingdom.dimension.equals(target.level().dimension()) || !kingdom.contains(target)) continue;
            if (target.getUUID().equals(kingdom.owner)) continue;
            LivingEntity owner = target.level().getPlayerByUUID(kingdom.owner);
            if (owner != null && AllyUtil.areAllies(owner, target)) continue;
            event.setCanceled(true);
            return;
        }
    }

    private static void tick(ServerLevel level, ServerPlayer owner, Kingdom kingdom) {
        kingdom.age++;
        runEvents(kingdom);
        if (kingdom.age % 20 == 0) showWorld(level, kingdom);
        Settings settings = settings(owner);

        if (kingdom.age % BIG_INTERVAL == 1) {
            int face = settings.face == RANDOM_FACE ? 1 + level.getRandom().nextInt(FACES) : settings.face;
            kingdom.bigFace = face;
            kingdom.bigAt = kingdom.age + SETTLE;
            PacketHandler.sendToNearbyPlayers(new PlayPhotonBlockEffectPacket("light_cone_dice", kingdom.pos, kingdom.offset.x, HEIGHT, kingdom.offset.z, BIG_SCALE, null, -1, false, true, null), level, kingdom.center, FX_RANGE);
            PacketHandler.sendToNearbyPlayers(new PlayPhotonBlockEffectPacket("light_cone_face_" + face, kingdom.pos, kingdom.offset.x, HEIGHT, kingdom.offset.z, BIG_SCALE, null, -1, false, true, null), level, kingdom.center, FX_RANGE);
        }
        if (kingdom.bigFace > 0 && kingdom.age >= kingdom.bigAt) {
            int face = kingdom.bigFace;
            kingdom.bigFace = 0;
            level.playSound(null, BlockPos.containing(kingdom.center.add(0, HEIGHT, 0)), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 6f, 0.5f + face * 0.1f);
            rollBig(level, owner, kingdom, face);
            AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.light_cone_world.big", face).withColor(0xFFe2bc5c));
        }

        if (kingdom.age % SMALL_INTERVAL == 1) {
            for (LivingEntity living : inside(level, kingdom)) {
                if (living == owner) continue;
                boolean ally = AllyUtil.areAllies(owner, living);
                int face = pick(level.getRandom(), ally ? settings.ally : settings.enemy);
                kingdom.small.put(living.getUUID(), face);
                double y = living.getBbHeight() + 0.9;
                UUID fx = UUID.randomUUID();
                PacketHandler.sendToNearbyPlayers(new PlayPhotonEntityEffectPacket("light_cone_dice", living.getId(), 0, y, 0, SMALL_SCALE, null, false, true, fx, false), level, living.position(), 96);
                PacketHandler.sendToNearbyPlayers(new PlayPhotonEntityEffectPacket("light_cone_face_" + face, living.getId(), 0, y, 0, SMALL_SCALE, null, false, true, UUID.randomUUID(), false), level, living.position(), 96);
            }
            kingdom.smallAt = kingdom.age + SETTLE;
        }
        if (!kingdom.small.isEmpty() && kingdom.age >= kingdom.smallAt) {
            Map<UUID, Integer> rolled = new HashMap<>(kingdom.small);
            kingdom.small.clear();
            for (Map.Entry<UUID, Integer> entry : rolled.entrySet()) {
                Entity entity = level.getEntity(entry.getKey());
                if (!(entity instanceof LivingEntity living) || !living.isAlive() || !kingdom.contains(living)) continue;
                rollSmall(level, owner, kingdom, living, entry.getValue());
            }
        }
    }

    private static int pick(RandomSource random, int[] weights) {
        int total = 0;
        for (int weight : weights) total += weight;
        if (total <= 0) return 1 + random.nextInt(FACES);
        int roll = random.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];
            if (roll < 0) return i + 1;
        }
        return FACES;
    }

    private static List<LivingEntity> inside(ServerLevel level, Kingdom kingdom) {
        AABB box = new AABB(kingdom.center, kingdom.center).inflate(RADIUS, VERTICAL, RADIUS);
        List<LivingEntity> list = new ArrayList<>();
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (!living.isAlive() || living instanceof ArmorStand || !kingdom.contains(living)) continue;
            if (living instanceof Player player && (player.isCreative() || player.isSpectator())) continue;
            list.add(living);
        }
        return list;
    }

    private static void rollBig(ServerLevel level, ServerPlayer owner, Kingdom kingdom, int face) {
        applying = true;
        try {
            if (face == 6) {
                AbilityUtil.addTargetLuck(owner, owner, 2000);
                invulnerable.put(owner.getUUID(), level.getGameTime() + INVULNERABLE_TICKS);
                return;
            }
            RandomSource random = level.getRandom();
            for (LivingEntity target : inside(level, kingdom)) {
                if (target == owner || AllyUtil.areAllies(owner, target)) continue;
                switch (face) {
                    case 1 -> harshest(level, kingdom, target, random);
                    case 2 -> {
                        for (int i = 0; i < 2; i++) {
                            String id = LIGHT_EVENTS[random.nextInt(LIGHT_EVENTS.length)];
                            queue(level, kingdom, target, () -> LuckHandler.forceMisfortune(level, target, id));
                        }
                        AbilityUtil.addTargetLuck(owner, target, -500);
                    }
                    case 3 -> {
                        AbilityUtil.setTargetLuck(owner, target, LuckComponent.HARD_MIN);
                        boolean grief = BeyonderData.isGriefingEnabled(owner);
                        for (int i = 0; i < 3; i++) {
                            queue(level, kingdom, target, () -> {
                                Vec3 at = target.position().add(random.nextGaussian() * 4, 0, random.nextGaussian() * 4);
                                CalamityAttractionAbility.spawnAt(level, at, 0, grief, owner);
                            });
                        }
                    }
                    case 4 -> LuckHandler.forceMisfortune(level, target, "debuff");
                    case 5 -> {
                        AbilityUtil.addTargetLuck(owner, target, -250);
                        target.getData(ModAttachments.LUCK_COMPONENT).armMisfire();
                    }
                    default -> {
                    }
                }
            }
        } finally {
            applying = false;
        }
    }

    private static void queue(ServerLevel level, Kingdom kingdom, LivingEntity target, Runnable event) {
        kingdom.events.add(() -> {
            if (target.isAlive() && target.level() == level) event.run();
        });
    }

    private static void runEvents(Kingdom kingdom) {
        if (kingdom.events.isEmpty()) return;
        int count = Math.max(EVENTS_PER_TICK, kingdom.events.size() / 60);
        applying = true;
        try {
            for (int i = 0; i < count && !kingdom.events.isEmpty(); i++) {
                kingdom.events.poll().run();
            }
        } finally {
            applying = false;
        }
    }

    private static void harshest(ServerLevel level, Kingdom kingdom, LivingEntity target, RandomSource random) {
        applyEvents(level, kingdom, target, random, BIG_EVENT_SHARE);
    }

    private static void applyEvents(ServerLevel level, Kingdom kingdom, LivingEntity target, RandomSource random, float share) {
        List<String> events = new ArrayList<>(List.of(MisfortuneGiftingAbility.LUCK_EVENTS));
        Collections.shuffle(events, new Random(random.nextLong()));
        int count = Math.max(1, Math.round(events.size() * share));
        Boolean[] heavy = {null};
        for (int i = 0; i < count; i++) {
            String id = events.get(i);
            queue(level, kingdom, target, () -> {
                boolean needsHeavy = HEAVY.contains(id);
                if (needsHeavy && heavy[0] == null) heavy[0] = heavyReady(level, kingdom, target);
                if (canOccur(level, target, id, !needsHeavy || heavy[0])) {
                    LuckHandler.forceMisfortune(level, target, id);
                } else {
                    target.hurt(ModDamageTypes.source(level, ModDamageTypes.UNLUCK), target.getMaxHealth() * MISSED_EVENT_DAMAGE);
                }
            });
        }
    }

    private static boolean canOccur(ServerLevel level, LivingEntity target, String id, boolean heavyAllowed) {
        if (!heavyAllowed) return false;
        return switch (id) {
            case "misfire", "seal", "seal_all" -> BeyonderData.isBeyonder(target);
            case "pit" -> (!(target instanceof Player player) || BeyonderData.isGriefingEnabled(player)) && holeFits(level, target);
            case "sink" -> target.isInWaterOrBubble()
                    && !(BeyonderData.isBeyonder(target) && "tyrant".equals(BeyonderData.getPathway(target)) && BeyonderData.getSequence(target) <= 4);
            case "aggro" -> !level.getEntitiesOfClass(Monster.class, target.getBoundingBox().inflate(40), monster -> monster.getTarget() != target).isEmpty();
            default -> true;
        };
    }

    private static boolean holeFits(ServerLevel level, LivingEntity target) {
        BlockPos feet = target.blockPosition();
        int solid = 0;
        for (int i = 1; i <= 10; i++) {
            BlockPos pos = feet.below(i);
            BlockState state = level.getBlockState(pos);
            if (state.getDestroySpeed(level, pos) < 0) return false;
            if (!state.isAir() && !state.canBeReplaced()) solid++;
        }
        return solid >= 6;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAbilityArm(AbilityUseEvent event) {
        if (echoing || dice.isEmpty() || event.isCanceled()) return;
        LivingEntity user = event.getEntity();
        SmallDie die = activeDie(user);
        if (die == null || die.face == 6) return;
        float chance = die.face == 1 ? 1f : MEDIUM_MISFIRE;
        if (user.getRandom().nextFloat() < chance) user.getData(ModAttachments.LUCK_COMPONENT).armMisfire();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onAbilityResult(AbilityUseEvent event) {
        if (echoing || dice.isEmpty()) return;
        LivingEntity user = event.getEntity();
        if (!(user.level() instanceof ServerLevel level)) return;
        SmallDie die = activeDie(user);
        if (die == null) return;
        if (event.isCanceled()) {
            if (die.face == 1) user.hurt(ModDamageTypes.source(level, ModDamageTypes.UNLUCK), user.getMaxHealth() * MISFIRE_DAMAGE);
            return;
        }
        Ability ability = event.getAbility();
        if (die.face != 6 || ability instanceof ToggleAbility || ability.isHoldable || ability instanceof LightConeWorldAbility) return;
        ServerScheduler.scheduleDelayed(ECHO_DELAY, () -> {
            if (!user.isAlive()) return;
            AbilityCooldownComponent cooldowns = user.getData(ModAttachments.COOLDOWN_COMPONENT);
            int remaining = cooldowns.getRemainingCooldown(ability.getId());
            cooldowns.getCooldowns().remove(ability.getId());
            echoing = true;
            try {
                ability.useAbility(level, user, false, false, false, false);
            } finally {
                echoing = false;
                if (remaining > 0) cooldowns.setCooldown(ability.getId(), remaining);
                AbilityCooldownComponent.syncToClient(user);
            }
        }, level);
    }

    private static SmallDie activeDie(LivingEntity user) {
        SmallDie die = dice.get(user.getUUID());
        if (die == null) return null;
        if (user.level().getGameTime() >= die.until) {
            dice.remove(user.getUUID());
            return null;
        }
        return die;
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (invulnerable.isEmpty()) return;
        LivingEntity entity = event.getEntity();
        Long until = invulnerable.get(entity.getUUID());
        if (until == null) return;
        if (entity.level().getGameTime() >= until) {
            invulnerable.remove(entity.getUUID());
            return;
        }
        event.setCanceled(true);
    }

    private static void rollSmall(ServerLevel level, ServerPlayer owner, Kingdom kingdom, LivingEntity holder, int face) {
        applying = true;
        try {
            RandomSource random = level.getRandom();
            LuckComponent luck = holder.getData(ModAttachments.LUCK_COMPONENT);
            int sequence = Mth.clamp(BeyonderData.isBeyonder(holder) ? BeyonderData.getSequence(holder) : 9, 0, 9);
            boolean grief = BeyonderData.isGriefingEnabled(owner);
            switch (face) {
                case 1 -> {
                    for (int i = 0; i < SEVERAL_DISASTERS; i++) {
                        Vec3 at = holder.position().add(random.nextGaussian() * 5, 0, random.nextGaussian() * 5);
                        CalamityAttractionAbility.spawnAt(level, at, sequence, grief, null);
                    }
                    applyEvents(level, kingdom, holder, random, SMALL_EVENT_SHARE);
                    AbilityUtil.setTargetLuck(owner, holder, LuckComponent.HARD_MIN / 2);
                }
                case 2 -> {
                    CalamityAttractionAbility.spawnAt(level, holder.position(), sequence, grief, null);
                    AbilityUtil.addTargetLuck(owner, holder, LuckComponent.HARD_MIN / 4);
                }
                case 4 -> refresh(holder, 0.1f);
                case 5 -> refresh(holder, 0.2f);
                case 6 -> {
                    if (luck.getLuck() < 0) AbilityUtil.setTargetLuck(owner, holder, 0);
                    AbilityUtil.addTargetLuck(owner, holder, 1000);
                    holder.heal(holder.getMaxHealth() * 0.3f);
                }
                default -> {
                }
            }
            if (face == 1 || face == 2 || face == 6) dice.put(holder.getUUID(), new SmallDie(face, level.getGameTime() + SMALL_INTERVAL));
            else dice.remove(holder.getUUID());
        } finally {
            applying = false;
        }
        if (holder instanceof ServerPlayer player) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.light_cone_world.small", face).withColor(face <= 2 ? 0xFFe27474 : face == 3 ? 0xFFc0f6fc : 0xFF7fd99a));
        }
    }

    private static void refresh(LivingEntity holder, float part) {
        holder.heal(holder.getMaxHealth() * part);
        AbilityCooldownComponent cooldowns = holder.getData(ModAttachments.COOLDOWN_COMPONENT);
        cooldowns.getCooldowns().replaceAll((id, ticks) -> Math.max(0, Math.round(ticks * (1f - part))));
        cooldowns.getCooldowns().entrySet().removeIf(entry -> entry.getValue() <= 0);
        AbilityCooldownComponent.syncToClient(holder);
    }

    private static boolean heavyReady(ServerLevel level, Kingdom kingdom, LivingEntity target) {
        long now = level.getGameTime();
        Long next = kingdom.heavy.get(target.getUUID());
        if (next != null && next > now) return false;
        kingdom.heavy.put(target.getUUID(), now + HEAVY_COOLDOWN);
        return true;
    }

    private static void showWorld(ServerLevel level, Kingdom kingdom) {
        for (ServerPlayer player : level.players()) {
            if (kingdom.shown.contains(player.getUUID())) continue;
            if (player.position().distanceToSqr(kingdom.center) > FX_RANGE * FX_RANGE) continue;
            kingdom.shown.add(player.getUUID());
            PacketHandler.sendToPlayer(player, new PlayCancellablePhotonBlockEffectPacket("light_cone_world", kingdom.pos, kingdom.offset.x, kingdom.offset.y, kingdom.offset.z, 1.0, null, -1, false, true, null, kingdom.worldFx));
        }
    }

    private static void end(MinecraftServer server, Kingdom kingdom) {
        kingdoms.remove(kingdom.owner);
        for (UUID id : kingdom.shown) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) PacketHandler.sendToPlayer(player, new CancelPhotonBlockEffectPacket(kingdom.worldFx));
        }
        ServerPlayer owner = server.getPlayerList().getPlayer(kingdom.owner);
        if (owner == null) return;
        CompoundTag tag = owner.getPersistentData().getCompound(SETTINGS);
        tag.putLong("ready", owner.level().getGameTime() + LOCKOUT);
        owner.getPersistentData().put(SETTINGS, tag);
    }

    public static boolean isActive(UUID owner) {
        return kingdoms.containsKey(owner);
    }

    private record Settings(int face, int[] enemy, int[] ally) {
    }

    private record SmallDie(int face, long until) {
    }

    private static final class Kingdom {
        private final UUID owner;
        private final ResourceKey<Level> dimension;
        private final Vec3 center;
        private final BlockPos pos;
        private final Vec3 offset;
        private final UUID worldFx = UUID.randomUUID();
        private final Set<UUID> shown = new HashSet<>();
        private final Map<UUID, Integer> small = new HashMap<>();
        private final Map<UUID, Long> heavy = new HashMap<>();
        private final Deque<Runnable> events = new ArrayDeque<>();
        private int age;

        private int bigFace;
        private int bigAt;
        private int smallAt;

        private Kingdom(UUID owner, ResourceKey<Level> dimension, Vec3 center) {
            this.owner = owner;
            this.dimension = dimension;
            this.center = center;
            this.pos = BlockPos.containing(center);
            this.offset = center.subtract(pos.getX(), pos.getY(), pos.getZ());
        }

        private boolean contains(LivingEntity entity) {
            double dx = entity.getX() - center.x;
            double dz = entity.getZ() - center.z;
            return dx * dx + dz * dz <= RADIUS * RADIUS && Math.abs(entity.getY() - center.y) <= VERTICAL;
        }
    }
}
