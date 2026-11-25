package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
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
    private static final int WORD_COOLDOWN = 20 * 3;
    private static final DustParticleOptions DOUBT = new DustParticleOptions(new Vector3f(0.52f, 0.11f, 0.84f), 1.2f);

    private static final Map<String, Long> SEVERED = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_WORDS = new ConcurrentHashMap<>();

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
        return 3;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.EVOKER_PREPARE_WOLOLO, SoundSource.PLAYERS, 0.5f, 0.6f);
        DemonessUtil.msg(entity, "ability.lotmcraft.instigative_nature.on");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
            serverLevel.sendParticles(player, DOUBT, true, entity.getX(), entity.getEyeY() - 0.1, entity.getZ(), 2, 0.15, 0.05, 0.15, 0);
        }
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

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        speaker.server.execute(() -> sowDiscord(speaker));
    }

    private static void sowDiscord(ServerPlayer speaker) {
        if (!(LOTMCraft.abilityHandler.getById(ID) instanceof InstigativeNatureAbility ability) || !ability.isActiveForEntity(speaker)) return;
        ServerLevel level = speaker.serverLevel();
        long now = level.getGameTime();
        Long last = LAST_WORDS.get(speaker.getUUID());
        if (last != null && now - last < WORD_COOLDOWN) return;
        LAST_WORDS.put(speaker.getUUID(), now);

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
                    a.displayClientMessage(Component.translatable("ability.lotmcraft.instigative_nature.doubt", b.getName()).withColor(DemonessUtil.COLOR), true);
                    b.displayClientMessage(Component.translatable("ability.lotmcraft.instigative_nature.doubt", a.getName()).withColor(DemonessUtil.COLOR), true);
                }
                for (ServerPlayer target : new ServerPlayer[]{a, b}) {
                    level.sendParticles(speaker, DOUBT, true, target.getX(), target.getEyeY() + 0.5, target.getZ(), 8, 0.25, 0.15, 0.25, 0);
                }
            }
        }
        if (any) {
            BeyonderData.reduceSpirituality(speaker, ability.getSpiritualityCost() * 6);
            speaker.playNotifySound(SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.4f, 1.4f);
            DemonessUtil.msg(speaker, "ability.lotmcraft.instigative_nature.sown");
        }
    }
}
