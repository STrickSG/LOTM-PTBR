package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazingHandler;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.Nullable;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class HolySongToggleAbility extends ToggleAbility {
    public static final String COURAGE_ID = "holy_song_courage_ability";
    public static final String RECOVER_ID = "holy_song_recover_ability";

    public static final double AURA_RADIUS = 5;
    public static final float REGEN_MULTIPLIER = 1.33f;
    private static final float DRAIN_PER_SECOND = 0.0015f;
    private static final float BASE_REGEN_PER_TICK = 0.0006f;
    private static final float SANITY_PER_PULSE = 0.05f;
    private static final int BUFF_TICKS = 30;
    private static final int SONG_LENGTH = 149 * 20;
    private static final ResourceLocation SONG_SOUND = ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.pigstep");

    private final boolean courage;
    private final Map<UUID, UUID> auras = new HashMap<>();
    private final Map<UUID, Integer> ages = new HashMap<>();

    public HolySongToggleAbility(String id, boolean courage) {
        super(id, "purification", "light_weak", "morale_boost");
        this.courage = courage;
        this.tickRate = 5;
        this.shouldBeHidden = true;
        this.canBeShared = false;
        this.hasOptimalDistance = false;
    }

    public boolean isCourage() {
        return courage;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 9));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected boolean shouldConsumeSpirituality(LivingEntity entity) {
        return false;
    }

    @Nullable
    public static HolySongToggleAbility get(boolean courage) {
        if (LOTMCraft.abilityHandler == null) return null;
        return LOTMCraft.abilityHandler.getById(courage ? COURAGE_ID : RECOVER_ID) instanceof HolySongToggleAbility song ? song : null;
    }

    @Nullable
    public static HolySongToggleAbility playing(LivingEntity entity) {
        for (boolean c : new boolean[]{true, false}) {
            HolySongToggleAbility song = get(c);
            if (song != null && song.isActiveForEntity(entity)) return song;
        }
        return null;
    }

    public static boolean isSinging(LivingEntity entity) {
        return playing(entity) != null;
    }

    public static float regenMultiplier(LivingEntity entity) {
        return entity.hasEffect(ModEffects.HYMN_OF_RECOVERY) ? REGEN_MULTIPLIER : 1f;
    }

    public void toggle(ServerLevel level, LivingEntity entity) {
        useAbility(level, entity, true, false, false, false);
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        Ability song = LOTMCraft.abilityHandler.getById("holy_song_ability");
        return super.canUse(entity, false, doesConsumeSpirituality, isCopied) && (song == null || song.hasAbility(entity, false) || !hasToHaveAbility);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        HolySongToggleAbility other = get(!courage);
        if (other != null) other.forceCancel(serverLevel, entity);

        auras.put(entity.getUUID(), FxHandler.playAtFeet(serverLevel, courage ? "holy_song_courage" : "holy_song_recover", entity));
        ages.put(entity.getUUID(), 0);
        level.playSound(null, entity, SoundEvents.MUSIC_DISC_PIGSTEP.value(), entity.getSoundSource(), 1.0f, 1.0f);

        if (courage) {
            for (LivingEntity listener : listeners(serverLevel, entity)) listener.removeEffect(ModEffects.LOOSING_CONTROL);
        }
        pulse(serverLevel, entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (lostSoul(entity)) {
            cancel(serverLevel, entity);
            return;
        }
        int age = ages.merge(entity.getUUID(), tickRate, Integer::sum);
        if (age % SONG_LENGTH < tickRate) {
            level.playSound(null, entity, SoundEvents.MUSIC_DISC_PIGSTEP.value(), entity.getSoundSource(), 1.0f, 1.0f);
        }

        if (entity instanceof Player player && !player.hasInfiniteMaterials()) {
            float max = maxSpirituality(player);
            float drain = max * DRAIN_PER_SECOND * tickRate / 20f;
            if (BeyonderData.getSpirituality(player) <= drain) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.holy_song.exhausted").withColor(0xffc94a));
                cancel(serverLevel, entity);
                return;
            }
            BeyonderData.reduceSpirituality(player, drain);
        }
        pulse(serverLevel, entity);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        FxHandler.cancelOnEntity(serverLevel, auras.remove(entity.getUUID()));
        ages.remove(entity.getUUID());
        if (entity.isAlive() && !entity.isRemoved()) {
            FxHandler.playAtFeet(serverLevel, courage ? "holy_song_end_courage" : "holy_song_end_recover", entity);
        }
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(entity) <= 64 * 64) {
                player.connection.send(new ClientboundStopSoundPacket(SONG_SOUND, entity.getSoundSource()));
            }
        }
    }

    private static boolean lostSoul(LivingEntity entity) {
        Ability song = LOTMCraft.abilityHandler.getById("holy_song_ability");
        if (song == null || song.hasNativeAbility(entity, false)) return false;
        return GrazingHandler.holderOf(entity, song) != null && GrazingHandler.soulFor(entity, song) == null;
    }

    private static float maxSpirituality(Player player) {
        return BeyonderData.getMaxSpirituality(BeyonderData.getPathway(player, true), BeyonderData.getSequence(player, false, true), player);
    }

    private static List<LivingEntity> listeners(ServerLevel level, LivingEntity singer) {
        List<LivingEntity> out = new ArrayList<>();
        out.add(singer);
        double r2 = AURA_RADIUS * AURA_RADIUS;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, singer.getBoundingBox().inflate(AURA_RADIUS))) {
            if (e == singer || !e.isAlive() || e.distanceToSqr(singer) > r2) continue;
            if (AllyUtil.areAllies(singer, e)) out.add(e);
        }
        return out;
    }

    private void pulse(ServerLevel level, LivingEntity singer) {
        Holder<MobEffect> hymn = courage ? ModEffects.HYMN_OF_COURAGE : ModEffects.HYMN_OF_RECOVERY;
        for (LivingEntity target : listeners(level, singer)) {
            if (target != singer && !target.hasEffect(hymn)) {
                FxHandler.playAtFeet(level, courage ? "holy_song_blessed_courage" : "holy_song_blessed_recover", target);
            }
            target.addEffect(new MobEffectInstance(hymn, BUFF_TICKS, 0, true, false, true));
            if (courage) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, BUFF_TICKS, 1, true, false, false));
                target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, BUFF_TICKS, 0, true, false, false));
            } else {
                target.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(SANITY_PER_PULSE, target);
                if (target instanceof Player player && BeyonderData.isBeyonder(player)) {
                    BeyonderData.incrementSpirituality(player, maxSpirituality(player) * BASE_REGEN_PER_TICK * (REGEN_MULTIPLIER - 1) * 5);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        HolySongToggleAbility song = playing(event.getEntity());
        if (song != null && event.getEntity().level() instanceof ServerLevel level) {
            song.auras.put(event.getEntity().getUUID(),
                    FxHandler.playAtFeet(level, song.courage ? "holy_song_courage" : "holy_song_recover", event.getEntity()));
        }
    }
}
