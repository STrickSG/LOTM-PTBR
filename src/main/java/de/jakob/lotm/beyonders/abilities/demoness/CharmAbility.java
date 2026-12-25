package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.abyss.passives.MaliceAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.Enthrallment;
import net.minecraft.world.phys.Vec3;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.network.packets.toClient.CharmPullPacket;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.DisabledAbilitiesComponent;
import de.jakob.lotm.attachments.MarionetteComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.demoness.common.CharmStacks;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.BalanceAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.FearResistanceAbility;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CharmAbility extends ToggleAbility {

    private static final HashMap<UUID, UUID> charmed = new HashMap<>();

    private static final double RANGE = 24;

    public CharmAbility(String id) {
        super(id, "charm");
        tickRate = 20;
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 6));
    }

    @Override
    public float getSpiritualityCost() {
        return 5;
    }

    public static HashMap<UUID, UUID> getCharmed() {
        return charmed;
    }

    public static void removeCharm(UUID targetUUID) {
        charmed.remove(targetUUID);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            for (ServerLevel level : server.getAllLevels()) {
                if (level.getEntity(targetUUID) instanceof LivingEntity living) {
                    CharmStacks.clear(living);
                    return;
                }
            }
        }
    }

    public static int cap(int sequence) {
        return switch (sequence) {
            case 6 -> 3;
            case 5 -> 4;
            case 4 -> 5;
            case 3 -> 6;
            case 2 -> 7;
            case 1 -> 8;
            default -> sequence <= 0 ? 10 : 2;
        };
    }

    public static boolean mythical(LivingEntity entity) {
        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        return transformation.isTransformed() && transformation.getTransformationIndex() == TransformationComponent.TransformationType.MYTHICAL_CREATURE.getIndex();
    }

    private static boolean looksAt(LivingEntity viewer, LivingEntity demoness, double threshold) {
        Vec3 toDemoness = demoness.getEyePosition().subtract(viewer.getEyePosition());
        double distance = toDemoness.length();
        if (distance < 1.0E-3) return false;
        return viewer.getLookAngle().dot(toDemoness.scale(1 / distance)) > threshold && viewer.hasLineOfSight(demoness);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        DemonessUtil.msg(entity, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.charm.aura_on");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        boolean shadowed = sequence <= 4 && ShadowConcealmentAbility.invisiblePlayers.contains(entity.getUUID()) && !InvisibilityAbility.invisiblePlayers.contains(entity.getUUID());
        if (entity.isInvisible() && !shadowed) return;
        int cap = cap(sequence) + (mythical(entity) ? 2 : 0);
        for (LivingEntity viewer : serverLevel.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(RANGE),
                living -> living != entity && living.isAlive() && !living.isSpectator() && living.distanceTo(entity) <= RANGE)) {
            if (AllyUtil.areAllies(entity, viewer)) continue;
            if (MaliceAuthorityAbility.isActiveFor(viewer)) {
                if (viewer instanceof ServerPlayer player && looksAt(viewer, entity, 0)) {
                    PacketHandler.sendToPlayer(player, new CharmPullPacket(entity.getId(), 0.5f * BalanceAbility.pullFactor(viewer), false));
                }
                continue;
            }
            if ((looksAt(viewer, entity, 0.95) || shadowed && viewer.distanceTo(entity) <= 6) && CharmStacks.stacks(viewer) < cap) {
                if (level.random.nextDouble() >= AbilityUtil.getSequenceResistanceFactor(sequence, BeyonderData.getSequence(viewer))
                        && !FearResistanceAbility.resists(viewer)
                        && CharmStacks.charm(entity, viewer, sequence, false, false) == CharmStacks.Result.CHARMED) {
                    getCharmed().put(viewer.getUUID(), entity.getUUID());
                }
            }
            Enthrallment.tryEnthrall(entity, viewer, sequence, cap);
            int stacks = CharmStacks.stacks(viewer);
            if (stacks <= 0 || !(viewer instanceof ServerPlayer player) || !looksAt(viewer, entity, 0)) continue;
            boolean lock = AbilityUtil.isTargetSignificantlyWeaker(sequence, BeyonderData.getSequence(viewer));
            PacketHandler.sendToPlayer(player, new CharmPullPacket(entity.getId(), stacks / (float) CharmStacks.MAX_STACKS * BalanceAbility.pullFactor(viewer), lock));
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        DemonessUtil.msg(entity, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.charm.aura_off");
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        Entity damager = event.getSource().getEntity();
        if (damager == null || !charmed.containsKey(damager.getUUID()) || !charmed.get(damager.getUUID()).equals(event.getEntity().getUUID())) return;
        charmed.remove(damager.getUUID());
        event.setNewDamage(0);
        if (event.getEntity() instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetActionBarTextPacket(Component.translatable("ability.lotmcraft.charm.blow_held_back").withColor(DemonessUtil.CHARM_COLOR)));
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 15);
    }
}
