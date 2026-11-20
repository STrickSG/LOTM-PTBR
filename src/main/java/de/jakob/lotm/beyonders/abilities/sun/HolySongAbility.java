package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.helper.FxHandler;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import java.util.UUID;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class HolySongAbility extends SelectableAbility {
    public HolySongAbility(String id) {
        super(id, 20, "purification", "light_weak", "morale_boost");
        hasOptimalDistance = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(5, 7, 10, 13, 15, 16, 17, 18, 19, 20));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2000f, 1000f, 670f, 380f, 325f, 237f, 170f, 150f, 100f, 80f));

    }

    @Override
    public Map<String, Integer> getRequirements() {
        Map<String, Integer> reqs = new HashMap<>();
        reqs.put("sun", 9);
        return reqs;
    }

    @Override
    protected float getSpiritualityCost() {
        return 24;
    }

    private static final int DURATION = 20 * 20;
    private static final ResourceLocation SONG_SOUND = ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.pigstep");

    private static final Map<UUID, Song> ACTIVE = new HashMap<>();

    private record Song(UUID task, UUID fx) {}

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.holy_song.courage", "ability.lotmcraft.holy_song.recover"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (selectedAbility) {
            case 0 -> courageSong(serverLevel, entity);
            case 1 -> recoverySong(serverLevel, entity);
        }
    }

    private void recoverySong(ServerLevel level, LivingEntity entity) {
        sing(level, entity, "holy_song_recover", () -> {
            BeyonderData.incrementSpirituality(entity, 4);
            entity.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(.05f, entity);
        });
    }

    private void courageSong(ServerLevel level, LivingEntity entity) {
        if (entity.hasEffect(ModEffects.LOOSING_CONTROL)) {
            entity.removeEffect(ModEffects.LOOSING_CONTROL);
        }
        AbilityUtil.getNearbyEntities(entity, level, entity.position(), 10, false, true).forEach(e -> {
            if (e.hasEffect(ModEffects.LOOSING_CONTROL)) {
                e.removeEffect(ModEffects.LOOSING_CONTROL);
            }
        });
        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, DURATION, 0, false, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, DURATION, 1, false, false, false));

        sing(level, entity, "holy_song_courage", () -> {});
    }

    private void sing(ServerLevel level, LivingEntity entity, String fx, Runnable everyQuarterSecond) {
        stopSong(level, entity);

        UUID fxId = FxHandler.playAtFeet(level, fx, entity);
        level.playSound(null, entity, SoundEvents.MUSIC_DISC_PIGSTEP.value(), entity.getSoundSource(), 1.0f, 1.0f);

        UUID[] task = new UUID[1];
        task[0] = ServerScheduler.scheduleForDuration(0, 5, DURATION, () -> {
            if (!entity.isAlive() || entity.isRemoved()) {
                stopSong(level, entity);
                return;
            }
            everyQuarterSecond.run();
        }, () -> {
            Song song = ACTIVE.get(entity.getUUID());
            if (song != null && song.task().equals(task[0])) stopSong(level, entity);
        }, level);

        ACTIVE.put(entity.getUUID(), new Song(task[0], fxId));
    }

    public static void stopSong(ServerLevel level, LivingEntity entity) {
        Song song = ACTIVE.remove(entity.getUUID());
        if (song == null) return;
        ServerScheduler.cancel(song.task());
        FxHandler.cancelOnEntity(level, song.fx());
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(entity) <= 64 * 64) {
                player.connection.send(new ClientboundStopSoundPacket(SONG_SOUND, entity.getSoundSource()));
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level) {
            stopSong(level, event.getEntity());
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        if ((entity.hasEffect(ModEffects.LOOSING_CONTROL) || NPCAI.health(entity) < 0.6f) && npcHasSub(entity, 1)) return 1;
        return entity.hasEffect(MobEffects.DAMAGE_BOOST) ? -1 : npcFirst(entity, 0);
    }
}
