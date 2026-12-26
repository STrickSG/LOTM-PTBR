package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.demoness.common.CharmStacks;
import java.util.Locale;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Container;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class InstigativeNatureAbility extends ToggleAbility {

    public static final String ID = "instigative_nature_ability";
    private static final double HEARING = 24;
    private static final double RANGE = 30;
    private static final int WORD_COOLDOWN = 20 * 3;

    private static final Map<String, Long> SEVERED = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_WORDS = EntityCleanup.track(new ConcurrentHashMap<>());

    public InstigativeNatureAbility(String id) {
        super(id);
        tickRate = 20;
        canBeUsedByNPC = false;
        canBeCopied = false;
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.EVOKER_PREPARE_WOLOLO, SoundSource.PLAYERS, 0.5f, 0.6f);
        DemonessUtil.msg(entity, "ability.lotmcraft.instigative_nature.on");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        DemonessUtil.msg(entity, "ability.lotmcraft.instigative_nature.off");
    }

    public static boolean severed(UUID first, UUID second) {
        if (SEVERED.isEmpty()) return false;
        Long until = SEVERED.get(key(first, second));
        if (until == null) return false;
        if (until < System.currentTimeMillis()) {
            SEVERED.remove(key(first, second));
            return false;
        }
        return true;
    }

    private static String key(UUID a, UUID b) {
        return a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        String text = event.getRawText();
        speaker.server.execute(() -> command(speaker, text));
    }

    private static void command(ServerPlayer speaker, String text) {
        if (!(LOTMCraft.abilityHandler.getById(ID) instanceof InstigativeNatureAbility ability) || !ability.isActiveForEntity(speaker)) return;
        ServerLevel level = speaker.serverLevel();
        long now = level.getGameTime();
        Long last = LAST_WORDS.get(speaker.getUUID());
        if (last != null && now - last < WORD_COOLDOWN) return;
        String[] words = text.trim().split("\\s+");
        for (int i = 1; i < words.length; i++) {
            String keyword = words[i].toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
            int cost = switch (keyword) {
                case "fight" -> 1;
                case "steal" -> 3;
                default -> 0;
            };
            if (cost == 0) continue;
            LivingEntity target = named(speaker, words[i - 1]);
            if (target == null) continue;
            LivingEntity victim = null;
            if (cost == 1) {
                victim = i + 1 < words.length ? named(speaker, words[i + 1]) : null;
                if (victim == null || victim == target) continue;
            }
            BlockPos chest = null;
            if (cost == 3) {
                chest = lookedChest(speaker);
                if (chest == null) {
                    DemonessUtil.msg(speaker, "ability.lotmcraft.instigative_nature.no_chest");
                    return;
                }
            }
            if (AbilityUtil.getSeqWithArt(speaker, ability) <= 6 && CharmStacks.stacks(target) >= 3) cost = Math.max(1, cost - 1);
            if (!InstigationAbility.consume(target, cost)) {
                DemonessUtil.msg(speaker, "ability.lotmcraft.instigative_nature.no_stacks", target.getName());
                return;
            }
            LAST_WORDS.put(speaker.getUUID(), now);
            boolean done = victim != null ? fight(level, target, victim) : steal(level, target, chest);
            if (done) {
                speaker.playNotifySound(SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.4f, 1.4f);
                DemonessUtil.msg(speaker, "ability.lotmcraft.instigative_nature.obeyed", target.getName());
            }
            return;
        }
        sowDiscord(speaker, ability);
    }

    private static float discordChance(int sequence) {
        return switch (sequence) {
            case 8 -> 0.15f;
            case 7 -> 0.18f;
            case 6 -> 0.22f;
            case 5 -> 0.26f;
            case 4 -> 0.33f;
            case 3 -> 0.4f;
            case 2 -> 0.47f;
            case 1 -> 0.54f;
            default -> 0.6f;
        };
    }

    private static void sowDiscord(ServerPlayer speaker, InstigativeNatureAbility ability) {
        ServerLevel level = speaker.serverLevel();
        LAST_WORDS.put(speaker.getUUID(), level.getGameTime());
        int sequence = AbilityUtil.getSeqWithArt(speaker, ability);
        List<ServerPlayer> listeners = new ArrayList<>(level.getPlayers(p -> p != speaker && p.distanceTo(speaker) <= HEARING && !p.isSpectator()));
        if (listeners.size() < 2) return;
        float chance = discordChance(sequence);
        int seconds = 30 + (8 - Math.min(8, sequence)) * 12;
        boolean any = false;
        for (int i = 0; i < listeners.size(); i++) {
            for (int j = i + 1; j < listeners.size(); j++) {
                ServerPlayer a = listeners.get(i), b = listeners.get(j);
                if (!AllyUtil.areAllies(a, b)) continue;
                int strongest = Math.min(DemonessUtil.sequenceOf(a), DemonessUtil.sequenceOf(b));
                double resisted = AbilityUtil.getSequenceResistanceFactor(sequence, strongest);
                if (level.random.nextFloat() >= chance * (1 - resisted)) continue;
                any = true;
                if (level.random.nextFloat() < 0.3f) {
                    AllyUtil.removeAllies(a, b);
                } else {
                    SEVERED.put(key(a.getUUID(), b.getUUID()), System.currentTimeMillis() + seconds * 1000L);
                    AbilityUtil.sendActionBar(a, Component.translatable("ability.lotmcraft.instigative_nature.doubt", b.getName()).withColor(DemonessUtil.COLOR));
                    AbilityUtil.sendActionBar(b, Component.translatable("ability.lotmcraft.instigative_nature.doubt", a.getName()).withColor(DemonessUtil.COLOR));
                }
            }
        }
        if (any) {
            BeyonderData.reduceSpirituality(speaker, 18);
            speaker.playNotifySound(SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.4f, 1.4f);
            DemonessUtil.msg(speaker, "ability.lotmcraft.instigative_nature.sown");
        }
    }

    private static LivingEntity named(ServerPlayer speaker, String word) {
        String name = word.replaceAll("[^A-Za-z0-9_]", "");
        if (name.isEmpty()) return null;
        for (LivingEntity living : speaker.serverLevel().getEntitiesOfClass(LivingEntity.class, speaker.getBoundingBox().inflate(RANGE),
                living -> living != speaker && living.isAlive() && living.distanceTo(speaker) <= RANGE)) {
            if (living instanceof Player player ? player.getGameProfile().getName().equalsIgnoreCase(name)
                    : living.hasCustomName() && living.getCustomName().getString().replaceAll("[^A-Za-z0-9_]", "").equalsIgnoreCase(name)) {
                return living;
            }
        }
        return null;
    }

    private static BlockPos lookedChest(ServerPlayer speaker) {
        if (!(speaker.pick(RANGE, 0, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        return speaker.level().getBlockEntity(hit.getBlockPos()) instanceof Container ? hit.getBlockPos() : null;
    }

    private static boolean fight(ServerLevel level, LivingEntity target, LivingEntity victim) {
        if (target instanceof Mob mob) {
            InstigationAbility.addAttackGoalIfAbsent(mob);
            mob.setTarget(victim);
            return true;
        }
        if (!(target instanceof ServerPlayer player)) return false;
        player.lookAt(EntityAnchorArgument.Anchor.EYES, victim.getEyePosition());
        List<Ability> moves = new ArrayList<>();
        for (Ability move : LOTMCraft.abilityHandler.getAllAbilitiesForEntity(player)) {
            if (move.baseDamage > 0 && !(move instanceof ToggleAbility) && move.canUse(player)) moves.add(move);
        }
        if (!moves.isEmpty()) {
            moves.get(level.random.nextInt(moves.size())).useAbility(level, player);
            return true;
        }
        if (player.distanceTo(victim) <= player.entityInteractionRange() + 1) {
            player.swing(InteractionHand.MAIN_HAND, true);
            player.attack(victim);
        }
        return true;
    }

    private static boolean steal(ServerLevel level, LivingEntity target, BlockPos chest) {
        if (!(level.getBlockEntity(chest) instanceof Container container)) return false;
        int slot = -1;
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (!container.getItem(i).isEmpty()) {
                slot = i;
                break;
            }
        }
        if (slot < 0) return false;
        Vec3 stand = Vec3.atBottomCenterOf(chest.above());
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos feet = chest.relative(direction);
            if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                    && !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()) {
                stand = Vec3.atBottomCenterOf(feet);
                break;
            }
        }
        target.teleportTo(stand.x, stand.y, stand.z);
        target.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(chest));
        ItemStack loot = container.removeItemNoUpdate(slot);
        container.setChanged();
        level.playSound(null, chest, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.6f, 1f);
        if (!(target instanceof Player player) || !player.getInventory().add(loot)) {
            if (!loot.isEmpty()) target.spawnAtLocation(loot);
        }
        return true;
    }
}
