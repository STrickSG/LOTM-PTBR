package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorWorld;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MirrorHideoutAbility extends ToggleAbility {

    public static final String ID = "mirror_hideout_ability";
    private static final ResourceLocation HIDDEN = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mirror_hideout");
    private static final String SEAL_CAUSE = "mirror_hideout";
    private record Hideout(BlockPos mirror, Vec3 spot) {
    }

    private static final Map<UUID, Hideout> HIDDEN_IN = new ConcurrentHashMap<>();

    public MirrorHideoutAbility(String id) {
        super(id);
        tickRate = 5;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canAlwaysBeUsed = true;
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 4;
    }

    public static boolean isHidden(LivingEntity entity) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(HIDDEN);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        BlockPos mirror = findMirror(serverLevel, player);
        if (mirror == null) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_hideout.no_mirror");
            ServerScheduler.scheduleDelayed(1, () -> forceCancel(serverLevel, player), serverLevel,
                    () -> AbilityUtil.getTimeInArea(player, new Location(player.position(), serverLevel)));
            return;
        }
        Hideout hideout = new Hideout(mirror, MirrorWorld.standNear(serverLevel, mirror, null));
        HIDDEN_IN.put(player.getUUID(), hideout);
        for (AttributeInstance attribute : new AttributeInstance[]{player.getAttribute(Attributes.MOVEMENT_SPEED), player.getAttribute(Attributes.JUMP_STRENGTH)}) {
            if (attribute == null) continue;
            attribute.removeModifier(HIDDEN);
            attribute.addTransientModifier(new AttributeModifier(HIDDEN, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        player.setNoGravity(true);
        player.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT).disableAbilityUsage(SEAL_CAUSE);
        serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), player.getX(), player.getY() + 1, player.getZ(), 20, 0.3, 0.6, 0.3, 0.05);
        serverLevel.playSound(null, mirror, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.1f, 1.4f);
        hold(player, hideout);
        DemonessUtil.msg(player, "ability.lotmcraft.mirror_hideout.hidden");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        Hideout hideout = HIDDEN_IN.get(player.getUUID());
        if (hideout == null) return;
        BlockPos mirror = hideout.mirror();
        if (!DemonessUtil.isMirror(serverLevel, mirror)) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_hideout.mirror_broken");
            forceCancel(serverLevel, player);
            return;
        }
        hold(player, hideout);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20, 0, false, false));
        if (player.tickCount % 20 == 0) {
            serverLevel.sendParticles(player, ParticleTypes.END_ROD, true, mirror.getX() + 0.5, mirror.getY() + 0.5, mirror.getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0.005);
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        Hideout hideout = HIDDEN_IN.remove(player.getUUID());
        for (AttributeInstance attribute : new AttributeInstance[]{player.getAttribute(Attributes.MOVEMENT_SPEED), player.getAttribute(Attributes.JUMP_STRENGTH)}) {
            if (attribute != null) attribute.removeModifier(HIDDEN);
        }
        player.setNoGravity(false);
        player.removeEffect(MobEffects.INVISIBILITY);
        player.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT).enableAbilityUsage(SEAL_CAUSE);
        if (hideout == null) return;
        Vec3 spot = hideout.spot();
        player.resetFallDistance();
        serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), spot.x, spot.y + 1, spot.z, 20, 0.3, 0.6, 0.3, 0.05);
        serverLevel.playSound(null, hideout.mirror(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1f, 1.2f);
    }

    private static void hold(ServerPlayer player, Hideout hideout) {
        Vec3 spot = hideout.spot();
        if (player.position().distanceToSqr(spot) > 0.01) {
            player.connection.teleport(spot.x, spot.y, spot.z, player.getYRot(), player.getXRot());
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
    }

    @Nullable
    private static BlockPos findMirror(ServerLevel level, ServerPlayer player) {
        BlockPos looked = DemonessUtil.lookedAtMirror(player, 6);
        return looked != null ? looked : DemonessUtil.nearestMirror(level, player.position().add(0, 1, 0), 3);
    }

    public static void leave(ServerPlayer player) {
        if (!isHidden(player) || !(LOTMCraft.abilityHandler.getById(ID) instanceof MirrorHideoutAbility ability)) return;
        ability.forceCancel(player.serverLevel(), player);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (isHidden(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && isHidden(event.getNewAboutToBeSetTarget())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) leave(player);
    }
}
