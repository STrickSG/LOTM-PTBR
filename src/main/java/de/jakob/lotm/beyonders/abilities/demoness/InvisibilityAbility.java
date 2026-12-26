package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessConcealment;
import net.minecraft.server.level.ServerPlayer;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Locale;
import net.neoforged.neoforge.event.ServerChatEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class InvisibilityAbility extends ToggleAbility {
    public static final HashSet<UUID> invisiblePlayers = new HashSet<>();

    private static final Map<UUID, Long> SPOKEN = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> EVADING = EntityCleanup.track(new ConcurrentHashMap<>());

    public static boolean evadesSenses(LivingEntity entity) {
        Long until = EVADING.get(entity.getUUID());
        if (until == null || until < entity.level().getGameTime() || !invisiblePlayers.contains(entity.getUUID())) return false;
        return !entity.hasEffect(MobEffects.CONFUSION) && !entity.hasEffect(de.jakob.lotm.effect.ModEffects.FEAR)
                && !entity.hasEffect(de.jakob.lotm.effect.ModEffects.LOOSING_CONTROL) && !entity.hasEffect(de.jakob.lotm.effect.ModEffects.PLEASURE);
    }

    public InvisibilityAbility(String id) {
        super(id);
        hasOptimalDistance = false;
        this.canBeCopied = false;
        autoClear = false;
        tickRate = 20;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 7));
    }

    @Override
    public float getSpiritualityCost() {
        return 4;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        // make invisible
        invisiblePlayers.add(entity.getUUID());
        DemonessConcealment.enter(entity);
        if (DemonessUtil.isDemoness(entity, 5)) EVADING.put(entity.getUUID(), level.getGameTime() + 20 * 8);
        conceal(entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (InteractionHandler.isInteractionPossible(new Location(entity.position(), level), "light_strong", AbilityUtil.getSeqWithArt(entity, this))) {
            cancel(serverLevel, entity);
            return;
        }
        conceal(entity);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        //make visible again
        invisiblePlayers.remove(entity.getUUID());
        if (!ShadowConcealmentAbility.invisiblePlayers.contains(entity.getUUID())) {
            entity.setInvisible(false);
            entity.removeEffect(MobEffects.INVISIBILITY);
        }
        DemonessConcealment.leave(entity);
        clearArtifactScaling(entity);
    }

    private static void conceal(LivingEntity entity) {
        entity.setInvisible(true);
        entity.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 20, false, false, false));
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        if (!super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied)) return false;
        if (!(entity instanceof ServerPlayer player) || BeyonderData.getSequence(player) < 7 || isActiveForEntity(player)) return true;
        Long spoken = SPOKEN.get(player.getUUID());
        if (spoken != null && player.serverLevel().getGameTime() - spoken <= 20 * 10) return true;
        DemonessUtil.msg(player, "ability.lotmcraft.invisibility.say_concealment");
        return false;
    }

    @SubscribeEvent
    public static void onConcealmentSpoken(ServerChatEvent event) {
        if (!event.getRawText().toLowerCase(Locale.ROOT).contains("concealment")) return;
        ServerPlayer player = event.getPlayer();
        SPOKEN.put(player.getUUID(), player.serverLevel().getGameTime());
    }

    @SubscribeEvent
    public static void onLivingTarget(LivingChangeTargetEvent event) {
        if(event.getNewAboutToBeSetTarget() != null && invisiblePlayers.contains(event.getNewAboutToBeSetTarget().getUUID())) {
            LivingEntity invisible = event.getNewAboutToBeSetTarget();
            LivingEntity attacker = event.getEntity();

            // Light source nearby reveals invisible entity
            Location invisLoc = new Location(invisible.position(), invisible.level());
            if(InteractionHandler.isInteractionPossible(invisLoc, "light_source")) {
                return; // Allow targeting
            }

            // Spirit Vision, Spectating, or Cull can see through invisibility
            ToggleAbility spiritVision = (ToggleAbility) LOTMCraft.abilityHandler.getById("spirit_vision_ability");
            if(spiritVision != null && spiritVision.isActiveForEntity(attacker) && DemonessConcealment.seesThrough(attacker, invisible)) {
                return;
            }
            Ability spectating = LOTMCraft.abilityHandler.getById("spectating_ability");
            if(spectating instanceof ToggleAbility spectatingToggle && spectatingToggle.isActiveForEntity(attacker)) {
                return;
            }
            Ability cull = LOTMCraft.abilityHandler.getById("cull_ability");
            if(cull instanceof ToggleAbility cullToggle && cullToggle.isActiveForEntity(attacker)) {
                return;
            }

            event.setCanceled(true);
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity) && !entity.hasEffect(MobEffects.INVISIBILITY) && (NPCAI.shouldEscape(entity) || NPCAI.recentlyHurt(entity, 40));
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return NPCAI.shouldEscape(entity) ? 3f : 1f;
    }
}
