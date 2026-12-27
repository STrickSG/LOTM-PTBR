package de.jakob.lotm.addons.compat;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.potions.PotionItemHandler;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A barriga do Obninsk (ritual do Cantor do Oceano, Tirano 5), sem depender dos outros mods.
 * <ul>
 *   <li>Hullback (Whaleborne), o caminho de confiança: um Hullback domado, no mar, engole o Tirano Sequência 6 que
 *   agacha e interage com ele segurando a poção do Cantor do Oceano. Lá dentro o canto dele ecoa; beber ali completa o ritual.</li>
 *   <li>Leviatã (Cataclysm) e Leviatã ou Bake Kujira (Myths of the Sea), o caminho violento: o golpe deles engole o
 *   Tirano Sequência 6 que está com a poção; lá dentro ele é digerido aos poucos e precisa beber depressa.</li>
 * </ul>
 * O interior de cada criatura é uma área de blocos de verdade na dimensão fechada {@code lotmcraft:obninsk_belly}.
 * Nenhum teletransporte entra nela (portas, coordenadas, Mundo Espiritual, comandos): só sendo engolido.
 * Sair é livre; agachar perto da boca pede para sair.
 */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ObninskBelly {
    private ObninskBelly() {}

    public static final ResourceKey<Level> BELLY = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "obninsk_belly"));

    private static final ResourceLocation HULLBACK = ResourceLocation.fromNamespaceAndPath("whaleborne", "hullback");
    private static final Set<ResourceLocation> DEVOURERS = Set.of(
            ResourceLocation.fromNamespaceAndPath("cataclysm", "the_leviathan"),
            ResourceLocation.fromNamespaceAndPath("myths_of_the_sea", "leviathan"),
            ResourceLocation.fromNamespaceAndPath("myths_of_the_sea", "bake_kujira"));
    private static final ResourceLocation HULLBACK_SING = ResourceLocation.fromNamespaceAndPath("whaleborne", "entity.hullback.sing");
    private static final ResourceLocation HULLBACK_HAPPY = ResourceLocation.fromNamespaceAndPath("whaleborne", "entity.hullback.happy");

    public static final int DUET_RADIUS = 32, DUET_TICKS = 20 * 30;
    private static final int LENGTH = 44, PLOT_SPACING = 512, BASE_Y = 100;
    private static final int EXIT_SNEAK_SECONDS = 2, SPIT_DELAY_SECONDS = 3;

    private static final String DATA = "LotmObninsk", DUET_UNTIL = "LotmHullbackDuet";
    private static final int COLOR = 0x5FB7E8, BAD = 0xFF7A7A;

    /** Jogadores sendo engolidos agora: os únicos que podem entrar na dimensão */
    private static final Set<UUID> ENTERING = new HashSet<>();

    // ------------------------------------------------------------------ util

    private static ResourceLocation typeOf(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
    }

    public static boolean isHullback(Entity entity) {
        return HULLBACK.equals(typeOf(entity));
    }

    public static boolean inside(Player player) {
        return player.level().dimension().equals(BELLY);
    }

    private static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    /** Tirano Sequência 6 com a poção do Cantor do Oceano na mão */
    private static boolean ready(Player player) {
        if (!BeyonderData.isBeyonder(player) || !"tyrant".equals(BeyonderData.getPathway(player))
                || BeyonderData.getSequence(player) != 6) return false;
        return isPotion(player.getMainHandItem()) || isPotion(player.getOffhandItem());
    }

    private static boolean isPotion(ItemStack stack) {
        return stack.is(PotionItemHandler.OCEAN_SONGSTER_POTION.get());
    }

    private static SoundEvent sound(ResourceLocation id, SoundEvent fallback) {
        SoundEvent s = BuiltInRegistries.SOUND_EVENT.get(id);
        return s != null ? s : fallback;
    }

    // métodos do Hullback, por reflexão (o Whaleborne é opcional)
    private static final ClassValue<Method> IS_TAMED = method("isTamed");
    private static final ClassValue<Method> MOUTH = method("setMouthTarget", float.class);

    private static ClassValue<Method> method(String name, Class<?>... args) {
        return new ClassValue<>() {
            @Override
            protected Method computeValue(Class<?> type) {
                for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
                    try {
                        return c.getDeclaredMethod(name, args);
                    } catch (NoSuchMethodException ignored) {}
                }
                return null;
            }
        };
    }

    public static boolean isTamed(Entity whale) {
        Method m = IS_TAMED.get(whale.getClass());
        if (m == null) return true;
        try {
            return (boolean) m.invoke(whale);
        } catch (Exception e) {
            return true;
        }
    }

    private static void openMouth(Entity whale, float target) {
        Method m = MOUTH.get(whale.getClass());
        if (m == null) return;
        try {
            m.invoke(whale, target);
        } catch (Exception ignored) {}
    }

    private static Entity root(Entity entity) {
        return entity instanceof PartEntity<?> part ? part.getParent() : entity;
    }

    // ------------------------------------------------------------------ entrar

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (handleInteract(event.getEntity(), event.getTarget(), event.getHand())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (handleInteract(event.getEntity(), event.getTarget(), event.getHand())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean handleInteract(Player player, Entity target, InteractionHand hand) {
        Entity whale = root(target);
        if (!isHullback(whale) || !player.isShiftKeyDown() || !ready(player)) return false;
        if (!(player instanceof ServerPlayer sp)) return true;
        if (hand != InteractionHand.MAIN_HAND) return true;
        if (!isTamed(whale)) {
            tell(sp, Component.translatable("lotmcraft.obninsk.not_tamed").withColor(BAD));
            return true;
        }
        if (!whale.isInWater()) {
            tell(sp, Component.translatable("lotmcraft.obninsk.not_water").withColor(BAD));
            return true;
        }
        swallow(sp, whale, false);
        return true;
    }

    /** Recebe também golpes cancelados por outras regras (aliados, invulnerabilidade): engolir não é dano */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || inside(player) || player.isCreative() || player.isSpectator()) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker == null) return;
        attacker = root(attacker);
        if (!DEVOURERS.contains(typeOf(attacker)) || !ready(player)) return;
        event.setCanceled(true);
        swallow(player, attacker, true);
    }

    private static void swallow(ServerPlayer player, Entity creature, boolean violent) {
        MinecraftServer server = player.server;
        ServerLevel belly = server.getLevel(BELLY);
        if (belly == null) return;
        Plots plots = Plots.get(server);
        int plot = plots.plotFor(creature.getUUID(), violent);
        BlockPos origin = origin(plot);
        if (!plots.built(plot)) {
            build(belly, origin, violent);
            plots.markBuilt(plot);
        }

        CompoundTag tag = new CompoundTag();
        tag.putUUID("creature", creature.getUUID());
        tag.putBoolean("violent", violent);
        tag.putInt("plot", plot);
        tag.putString("fromDim", player.level().dimension().location().toString());
        tag.putDouble("fx", player.getX());
        tag.putDouble("fy", player.getY());
        tag.putDouble("fz", player.getZ());
        tag.putInt("seq", BeyonderData.getSequence(player));
        tag.putInt("seconds", 0);
        data(player).put(DATA, tag);

        if (!violent) {
            openMouth(creature, 1.0F);
            creature.level().playSound(null, creature.blockPosition(), sound(HULLBACK_HAPPY, SoundEvents.DOLPHIN_PLAY), SoundSource.NEUTRAL, 3, 0.8F);
        } else {
            creature.level().playSound(null, creature.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 3, 0.6F);
        }

        Vec3 spawn = spawnPoint(origin, violent);
        ENTERING.add(player.getUUID());
        try {
            player.teleportTo(belly, spawn.x, spawn.y, spawn.z, 0F, 0F);
        } finally {
            ENTERING.remove(player.getUUID());
        }
        player.fallDistance = 0;
        tell(player, Component.translatable(violent ? "lotmcraft.obninsk.swallowed_violent" : "lotmcraft.obninsk.swallowed_hullback")
                .withColor(violent ? BAD : COLOR));
        player.sendSystemMessage(Component.translatable("lotmcraft.obninsk.exit_hint").withColor(0xAAAAAA));
    }

    /** Ninguém entra na barriga por teletransporte: só sendo engolido */
    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (!event.getDimension().equals(BELLY)) return;
        if (ENTERING.contains(event.getEntity().getUUID())) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof ServerPlayer player)
            tell(player, Component.translatable("lotmcraft.obninsk.closed").withColor(BAD));
    }

    // ------------------------------------------------------------------ lá dentro

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !inside(player)) return;
        CompoundTag tag = data(player).getCompound(DATA);
        if (tag.isEmpty()) {
            if (player.tickCount % 20 == 0) leave(player, null);
            return;
        }
        boolean violent = tag.getBoolean("violent");
        BlockPos origin = origin(tag.getInt("plot"));

        // agachado perto da boca: pedir para sair
        if (player.getZ() - origin.getZ() < 7 && player.isShiftKeyDown()) {
            int sneak = tag.getInt("sneak") + 1;
            tag.putInt("sneak", sneak);
            if (sneak >= EXIT_SNEAK_SECONDS * 20) {
                leave(player, tag);
                return;
            }
        } else if (tag.getInt("sneak") > 0) {
            tag.putInt("sneak", 0);
        }

        if (player.tickCount % 20 != 0) return;
        ServerLevel level = player.serverLevel();
        int seconds = tag.getInt("seconds") + 1;
        tag.putInt("seconds", seconds);

        // o coração bate
        BlockPos heart = origin.offset(0, 2, LENGTH - 4);
        level.playSound(null, heart, SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 2.5F, violent ? 0.7F : 0.9F);

        if (!violent) {
            // o canto ecoa, e as vozes do mar pesam
            if (seconds % 7 == 1)
                level.playSound(null, player.blockPosition(), sound(HULLBACK_SING, SoundEvents.AMBIENT_UNDERWATER_LOOP_ADDITIONS_ULTRA_RARE),
                        SoundSource.NEUTRAL, 2.0F, 1.0F);
            if (seconds % 5 == 0) {
                SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT);
                sanity.decreaseSanityAndSync(0.005F, player);
            }
        } else {
            // digestão: o dano cresce a cada segundo
            float damage = 1.0F + seconds / 5.0F;
            player.hurt(player.damageSources().magic(), damage);
            if (seconds % 3 == 0)
                level.sendParticles(ParticleTypes.FALLING_LAVA, player.getX(), player.getY() + 2.2, player.getZ(), 6, 1.5, 0.2, 1.5, 0);
        }

        // avançou: é devolvido ao mar
        if (BeyonderData.getSequence(player) < tag.getInt("seq")) {
            int spit = tag.getInt("spit") + 1;
            tag.putInt("spit", spit);
            if (spit >= SPIT_DELAY_SECONDS) leave(player, tag);
        }
    }

    /** Sai da barriga: perto da criatura, se ela ainda existir; senão onde foi engolido */
    private static void leave(ServerPlayer player, CompoundTag tag) {
        MinecraftServer server = player.server;
        boolean advanced = tag != null && BeyonderData.getSequence(player) < tag.getInt("seq");
        boolean violent = tag != null && tag.getBoolean("violent");
        data(player).remove(DATA);

        ServerLevel target = server.overworld();
        Vec3 pos = Vec3.atCenterOf(target.getSharedSpawnPos());
        if (tag != null) {
            ResourceLocation dim = ResourceLocation.tryParse(tag.getString("fromDim"));
            ServerLevel from = dim == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
            if (from != null) {
                target = from;
                pos = new Vec3(tag.getDouble("fx"), tag.getDouble("fy"), tag.getDouble("fz"));
                Entity creature = from.getEntity(tag.getUUID("creature"));
                if (creature != null && creature.isAlive()) {
                    // logo acima da criatura (no convés do Hullback, na água sobre o Leviatã), num lugar livre
                    pos = safeSpot(from, creature.position().add(0, creature.getBbHeight() + 0.5, 0));
                    if (!violent) openMouth(creature, 0.0F);
                    from.playSound(null, creature.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.NEUTRAL, 2, 0.7F);
                }
            }
        }
        pos = safeSpot(target, pos);
        player.teleportTo(target, pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0;
        if (advanced) {
            tell(player, Component.translatable(violent ? "lotmcraft.obninsk.spit_violent" : "lotmcraft.obninsk.spit_done").withColor(COLOR));
        } else {
            tell(player, Component.translatable("lotmcraft.obninsk.spit").withColor(0xAAAAAA));
        }
    }

    /** O primeiro lugar, do ponto para cima, onde o corpo cabe (pés e cabeça sem bloco sólido) */
    private static Vec3 safeSpot(ServerLevel level, Vec3 at) {
        BlockPos base = BlockPos.containing(at);
        for (int dy = 0; dy <= 24; dy++) {
            BlockPos feet = base.above(dy);
            if (free(level, feet) && free(level, feet.above())) return new Vec3(at.x, feet.getY(), at.z);
        }
        return at;
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    /** Saiu por conta própria (poderes, morte, comandos): o ritual não foi feito */
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!event.getFrom().equals(BELLY) || !(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag tag = data(player).getCompound(DATA);
        if (tag.isEmpty()) return;
        data(player).remove(DATA);
        if (BeyonderData.getSequence(player) >= tag.getInt("seq"))
            tell(player, Component.translatable("lotmcraft.obninsk.left_early").withColor(BAD));
    }

    /** Morreu digerido: os itens não ficam presos na barriga, caem no mar onde foi engolido */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !inside(player)) return;
        CompoundTag tag = data(player).getCompound(DATA);
        ServerLevel from = null;
        Vec3 pos = null;
        if (!tag.isEmpty()) {
            ResourceLocation dim = ResourceLocation.tryParse(tag.getString("fromDim"));
            from = dim == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
            pos = new Vec3(tag.getDouble("fx"), tag.getDouble("fy"), tag.getDouble("fz"));
            if (from != null) {
                Entity creature = from.getEntity(tag.getUUID("creature"));
                if (creature != null && creature.isAlive()) pos = creature.position().add(0, creature.getBbHeight() + 1, 0);
            }
        }
        if (from == null) {
            from = player.server.overworld();
            pos = Vec3.atCenterOf(from.getSharedSpawnPos());
        }
        for (ItemEntity drop : event.getDrops()) {
            ItemEntity moved = new ItemEntity(from, pos.x, pos.y, pos.z, drop.getItem().copy());
            moved.setDefaultPickUpDelay();
            from.addFreshEntity(moved);
        }
        event.setCanceled(true);
    }

    /** Renasceu: já não está em barriga nenhuma */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        data(event.getEntity()).remove(DATA);
    }

    /** A criatura morreu: quem estava dentro sai */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide || !(isHullback(dead) || DEVOURERS.contains(typeOf(dead)))) return;
        ServerLevel belly = ((ServerLevel) dead.level()).getServer().getLevel(BELLY);
        if (belly == null) return;
        for (ServerPlayer player : List.copyOf(belly.players())) {
            CompoundTag tag = data(player).getCompound(DATA);
            if (!tag.isEmpty() && tag.hasUUID("creature") && tag.getUUID("creature").equals(dead.getUUID())) {
                tag.putDouble("fx", dead.getX());
                tag.putDouble("fy", dead.getY() + 1);
                tag.putDouble("fz", dead.getZ());
                leave(player, tag);
            }
        }
    }

    // ------------------------------------------------------------------ canto em dupla

    /**
     * O Canto da Sereia perto de um Hullback domado: ele canta junto. Devolve true se cantou.
     * Enquanto dura, as músicas do Tirano têm o dobro de alcance e 50% a mais de duração.
     */
    public static boolean startDuet(ServerLevel level, LivingEntity singer) {
        Entity whale = nearestTamedHullback(level, singer);
        if (whale == null) return false;
        singer.getPersistentData().putLong(DUET_UNTIL, level.getGameTime() + DUET_TICKS);
        openMouth(whale, 0.6F);
        level.playSound(null, whale.blockPosition(), sound(HULLBACK_SING, SoundEvents.DOLPHIN_AMBIENT), SoundSource.NEUTRAL, 5.0F, 1.0F);
        level.sendParticles(ParticleTypes.NOTE, whale.getX(), whale.getY() + whale.getBbHeight() + 1, whale.getZ(), 16, 2.5, 0.8, 2.5, 1);
        if (singer instanceof ServerPlayer player) tell(player, Component.translatable("lotmcraft.obninsk.duet").withColor(COLOR));
        return true;
    }

    public static boolean inDuet(LivingEntity singer) {
        return singer.getPersistentData().getLong(DUET_UNTIL) > singer.level().getGameTime();
    }

    public static double duetRange(LivingEntity singer) {
        return inDuet(singer) ? 2.0 : 1.0;
    }

    public static double duetTime(LivingEntity singer) {
        return inDuet(singer) ? 1.5 : 1.0;
    }

    /** Quem está nas costas do Hullback que canta em dupla com o cantor */
    public static List<Player> crew(ServerLevel level, LivingEntity singer) {
        Entity whale = nearestTamedHullback(level, singer);
        if (whale == null) return List.of();
        AABB deck = whale.getBoundingBox().inflate(1.5, 4, 1.5);
        return level.getEntitiesOfClass(Player.class, deck, p -> p != singer && p.isAlive());
    }

    private static Entity nearestTamedHullback(ServerLevel level, LivingEntity singer) {
        Entity best = null;
        double bestDist = DUET_RADIUS * DUET_RADIUS;
        for (Entity e : level.getEntities(singer, singer.getBoundingBox().inflate(DUET_RADIUS), ObninskBelly::isHullback)) {
            if (!isTamed(e)) continue;
            double d = e.distanceToSqr(singer);
            if (d <= bestDist) { best = e; bestDist = d; }
        }
        return best;
    }

    // ------------------------------------------------------------------ o interior

    private static BlockPos origin(int plot) {
        return new BlockPos(plot * PLOT_SPACING, BASE_Y, 0);
    }

    private static Vec3 spawnPoint(BlockPos origin, boolean violent) {
        return new Vec3(origin.getX() + 0.5, origin.getY() + floorY(halfHeight(8)) + 1, origin.getZ() + 8.5);
    }

    private static double halfWidth(int z) {
        double t = Math.min(1, Math.min(z / 8.0, (LENGTH - z) / 6.0));
        return 3.5 + 3.5 * Math.max(0, t);
    }

    private static double halfHeight(int z) {
        double t = Math.min(1, Math.min(z / 8.0, (LENGTH - z) / 6.0));
        return 3.0 + 3.0 * Math.max(0, t);
    }

    /** O piso é plano do começo ao fim: sem degraus entre o fundo e a boca */
    private static final int FLOOR = -3;

    private static int floorY(double b) {
        return FLOOR;
    }

    /** Uma barriga de carne: costelas de osso, um poço no estômago, coisas engolidas e o coração no fundo */
    private static void build(ServerLevel level, BlockPos o, boolean violent) {
        RandomSource random = RandomSource.create(o.asLong());
        BlockState[] flesh = violent
                ? new BlockState[]{Blocks.NETHER_WART_BLOCK.defaultBlockState(), Blocks.CRIMSON_HYPHAE.defaultBlockState(), Blocks.RED_TERRACOTTA.defaultBlockState()}
                : new BlockState[]{Blocks.PINK_TERRACOTTA.defaultBlockState(), Blocks.RED_TERRACOTTA.defaultBlockState(), Blocks.RED_MUSHROOM_BLOCK.defaultBlockState()};
        BlockState rib = Blocks.BONE_BLOCK.defaultBlockState();
        BlockState light = violent ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : Blocks.SHROOMLIGHT.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        int flags = 2;

        for (int z = -1; z <= LENGTH + 1; z++) {
            int zz = Math.max(0, Math.min(LENGTH, z));
            double a = halfWidth(zz), b = halfHeight(zz);
            int floor = floorY(b);
            boolean ribRow = z % 6 == 3 && z > 6 && z < LENGTH - 4;
            for (int x = (int) -a - 2; x <= (int) a + 2; x++) {
                for (int y = (int) -b - 2; y <= (int) b + 2; y++) {
                    double d = (x * x) / (a * a) + (y * y) / (b * b);
                    BlockPos pos = o.offset(x, y, z);
                    BlockState state;
                    boolean cap = z < 0 || z > LENGTH;
                    if (d <= 1 && !cap) {
                        if (y > floor) state = (ribRow && d > 0.82 && y > floor + 1) ? rib : air;
                        else state = flesh[random.nextInt(10) < 6 ? 0 : (random.nextBoolean() ? 1 : 2)];
                    } else if (d <= 1.7 || (cap && d <= 1.7)) {
                        if (ribRow && y > floor) state = rib;
                        else if (y > b * 0.7 && z % 8 == 4 && Math.abs(x) <= 1 && d <= 1.25) state = light;
                        else state = flesh[random.nextInt(10) < 6 ? 0 : (random.nextBoolean() ? 1 : 2)];
                    } else continue;
                    level.setBlock(pos, state, flags);
                }
            }
        }

        // a boca: barbatanas penduradas (Hullback) ou dentes (Leviatã)
        int mouthFloor = floorY(halfHeight(1));
        for (int x = -3; x <= 3; x++) {
            for (int y = mouthFloor + 3; y <= (int) halfHeight(1); y++) {
                level.setBlock(o.offset(x, y, 1), violent ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.DARK_OAK_FENCE.defaultBlockState(), flags);
            }
        }

        // o estômago: um poço (água; no Leviatã, sobre magma)
        int midFloor = floorY(halfHeight(30));
        for (int z = 26; z <= 35; z++) {
            for (int x = -3; x <= 3; x++) {
                if (x * x / 9.0 + (z - 30.5) * (z - 30.5) / 25.0 > 1) continue;
                level.setBlock(o.offset(x, midFloor, z), Blocks.WATER.defaultBlockState(), flags);
                level.setBlock(o.offset(x, midFloor - 1, z), violent ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.CLAY.defaultBlockState(), flags);
            }
        }

        // coisas engolidas
        int f = floorY(halfHeight(16)) + 1;
        if (!violent) {
            level.setBlock(o.offset(-4, f, 15), Blocks.BARREL.defaultBlockState(), flags);
            level.setBlock(o.offset(-4, f + 1, 15), Blocks.BARREL.defaultBlockState(), flags);
            level.setBlock(o.offset(4, f, 18), Blocks.CHEST.defaultBlockState(), flags);
            RandomizableContainer.setBlockEntityLootTable(level, random, o.offset(-4, f, 15), BuiltInLootTables.SHIPWRECK_SUPPLY);
            RandomizableContainer.setBlockEntityLootTable(level, random, o.offset(4, f, 18), BuiltInLootTables.SHIPWRECK_TREASURE);
            for (int[] p : new int[][]{{2, 13}, {3, 13}, {-2, 21}, {-3, 22}, {1, 23}}) {
                level.setBlock(o.offset(p[0], f, p[1]), Blocks.SPRUCE_PLANKS.defaultBlockState(), flags);
            }
            level.setBlock(o.offset(2, f + 1, 13), Blocks.SPRUCE_STAIRS.defaultBlockState(), flags);
            level.setBlock(o.offset(-1, f, 11), Blocks.DRIED_KELP_BLOCK.defaultBlockState(), flags);
        } else {
            level.setBlock(o.offset(4, f, 18), Blocks.CHEST.defaultBlockState(), flags);
            RandomizableContainer.setBlockEntityLootTable(level, random, o.offset(4, f, 18), BuiltInLootTables.BURIED_TREASURE);
            for (int[] p : new int[][]{{-3, 14}, {-4, 15}, {3, 21}, {-2, 23}}) {
                level.setBlock(o.offset(p[0], f, p[1]), Blocks.BONE_BLOCK.defaultBlockState(), flags);
            }
            level.setBlock(o.offset(-3, f + 1, 14), Blocks.SKELETON_SKULL.defaultBlockState(), flags);
        }

        // o coração, no fundo
        int hz = LENGTH - 4, hy = floorY(halfHeight(hz)) + 2;
        for (int x = -1; x <= 1; x++)
            for (int y = -1; y <= 1; y++)
                for (int z = -1; z <= 1; z++)
                    level.setBlock(o.offset(x, hy + y, hz + z), Blocks.RED_CONCRETE.defaultBlockState(), flags);
        level.setBlock(o.offset(0, hy, hz - 1), Blocks.REDSTONE_BLOCK.defaultBlockState(), flags);
        for (int i = 2; i <= 4; i++) {
            level.setBlock(o.offset(-i, hy + i - 1, hz), Blocks.CRIMSON_HYPHAE.defaultBlockState(), flags);
            level.setBlock(o.offset(i, hy + i - 1, hz), Blocks.CRIMSON_HYPHAE.defaultBlockState(), flags);
        }
    }

    // ------------------------------------------------------------------ áreas

    /** Qual área da dimensão é o interior de qual criatura */
    public static final class Plots extends SavedData {
        private static final String NAME = "lotmcraft_obninsk_plots";
        private final Map<UUID, Integer> plots = new HashMap<>();
        private final Set<Integer> built = new HashSet<>();
        private int next = 0;

        public static Plots get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Plots::new, Plots::load, null), NAME);
        }

        int plotFor(UUID creature, boolean violent) {
            Integer p = plots.get(creature);
            if (p == null) {
                p = next++;
                plots.put(creature, p);
                setDirty();
            }
            return p;
        }

        boolean built(int plot) {
            return built.contains(plot);
        }

        void markBuilt(int plot) {
            if (built.add(plot)) setDirty();
        }

        @Override
        public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
            ListTag list = new ListTag();
            plots.forEach((id, p) -> {
                CompoundTag e = new CompoundTag();
                e.putUUID("id", id);
                e.putInt("plot", p);
                e.putBoolean("built", built.contains(p));
                list.add(e);
            });
            tag.put("plots", list);
            tag.putInt("next", next);
            return tag;
        }

        public static Plots load(CompoundTag tag, HolderLookup.Provider provider) {
            Plots data = new Plots();
            for (Tag t : tag.getList("plots", Tag.TAG_COMPOUND)) {
                CompoundTag e = (CompoundTag) t;
                data.plots.put(e.getUUID("id"), e.getInt("plot"));
                if (e.getBoolean("built")) data.built.add(e.getInt("plot"));
            }
            data.next = tag.getInt("next");
            return data;
        }
    }
}
