package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.util.scheduling.ServerScheduler;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import net.minecraft.world.level.LightLayer;
import net.minecraft.core.BlockPos;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessConcealment;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.DisplayShadowParticlesPacket;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ShadowConcealmentAbility extends ToggleAbility {
    public static final HashSet<UUID> invisiblePlayers = new HashSet<>();

    public ShadowConcealmentAbility(String id) {
        super(id);
        hasOptimalDistance = false;
        autoClear = false;
        tickRate = 20;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 9));
    }

    @Override
    public float getSpiritualityCost() {
        return 3;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (lit(serverLevel, entity)) {
            DemonessUtil.msg(entity, "ability.lotmcraft.shadow_concealment.too_bright");
            ServerScheduler.scheduleDelayed(1, () -> forceCancel(serverLevel, entity));
            return;
        }
        // make invisible
        invisiblePlayers.add(entity.getUUID());
        DemonessConcealment.enter(entity);
        conceal(entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (lit(serverLevel, entity) || InteractionHandler.isInteractionPossible(new Location(entity.position(), level), "light_source", AbilityUtil.getSeqWithArt(entity, this))) {
            DemonessUtil.msg(entity, "ability.lotmcraft.shadow_concealment.too_bright");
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
        if (!InvisibilityAbility.invisiblePlayers.contains(entity.getUUID())) {
            entity.setInvisible(false);
            entity.removeEffect(MobEffects.INVISIBILITY);
        }
        DemonessConcealment.leave(entity);
        clearArtifactScaling(entity);
    }

    private static boolean lit(ServerLevel level, LivingEntity entity) {
        BlockPos pos = BlockPos.containing(entity.getEyePosition());
        if (level.getBrightness(LightLayer.BLOCK, pos) >= 11) return true;
        return level.isDay() && !level.isRaining() && level.getBrightness(LightLayer.SKY, pos) >= 12;
    }

    private static void conceal(LivingEntity entity) {
        entity.setInvisible(true);
        entity.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 20, false, false, false));
    }

    @SubscribeEvent
    public static void onLivingTarget(LivingChangeTargetEvent event) {
        if(event.getNewAboutToBeSetTarget() != null && invisiblePlayers.contains(event.getNewAboutToBeSetTarget().getUUID())) {
            LivingEntity invisible = event.getNewAboutToBeSetTarget();
            LivingEntity attacker = event.getEntity();

            // Light source nearby reveals concealed entity
            Location invisLoc = new Location(invisible.position(), invisible.level());
            if(InteractionHandler.isInteractionPossible(invisLoc, "light_source")) {
                return;
            }

            // Spirit Vision, Spectating, or Cull can see through concealment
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
