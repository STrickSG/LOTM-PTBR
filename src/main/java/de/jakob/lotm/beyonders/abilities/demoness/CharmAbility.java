package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.DisabledAbilitiesComponent;
import de.jakob.lotm.attachments.MarionetteComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.abyss.passives.MaliceAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerLookAtPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CharmAbility extends Ability {
    private static final HashMap<UUID, UUID> charmed = new HashMap<>();
    private static final HashSet<UUID> onCharmedCooldown = new HashSet<>();

    public CharmAbility(String id) {
        super(id, 2, "charm");
        optimalDistance = 8.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2500f, 1000f, 750f, 360f, 280f, 200f, 150f, 100f, 40f, 40f));

    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 6));
    }

    @Override
    public float getSpiritualityCost() {
        return 40;
    }

    public static HashMap<UUID, UUID> getCharmed() {
        return charmed;
    }

    public static void removeCharm(UUID targetUUID) {
        charmed.remove(targetUUID);
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        LivingEntity target = AbilityUtil.getTargetEntity(entity, 15, 1.5f);
        if(target == null) {
            if(entity instanceof ServerPlayer player) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.literal("No entity to charm found.").withColor(0xFFf980ff));
                player.connection.send(packet);
            }
            return;
        }

        int casterSequence = AbilityUtil.getSeqWithArt(entity, this);
        if(VisionaryHandler.shouldFailAndTrigger(casterSequence, entity, target, this)){
            return;
        }

        if(de.jakob.lotm.beyonders.abilities.sun.passives.HorrorImmunityAbility.blocks(entity, target, casterSequence)) return;

        if(charmed.containsKey(target.getUUID()) || onCharmedCooldown.contains(target.getUUID())) {
            if(entity instanceof ServerPlayer player) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.literal("The entity was charmed already.").withColor(0xFFf980ff));
                player.connection.send(packet);
            }
            return;
        }

        onCharmedCooldown.add(target.getUUID());

        // Charm vs Battle Hypnosis: charm prevails if caster has lower (stronger) sequence
        DisabledAbilitiesComponent disabledComp = target.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
        if(disabledComp.isAbilityUsageDisabled()) {
            if(!BeyonderData.isBeyonder(target) || casterSequence <= BeyonderData.getSequence(target)) {
                disabledComp.enableAbilityUsage("battle_hypnosis_disable_beyonder_powers");
                disabledComp.enableAbilityUsage("battle_hypnosis_freeze");
                target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            } else {
                if(entity instanceof ServerPlayer player) {
                    ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.literal("Battle Hypnosis is too strong to charm.").withColor(0xFFf980ff));
                    player.connection.send(packet);
                }
                return;
            }
        }

        // Charm overrides Instigation on the same target
        if(target instanceof Mob mob && mob.getTarget() != null) {
            mob.setTarget(null);
        }


        // Charm can break puppet soldier loyalty
        if(target instanceof BeyonderNPCEntity npc && npc.isPuppetWarrior()) {
            if(SubordinateUtils.isSubordinate(target)) {
                SubordinateUtils.release(target);
            }
        }

        // Charm can contest marionette link - charm must be at least one seq stronger
        MarionetteComponent marionetteComp = target.getData(ModAttachments.MARIONETTE_COMPONENT.get());
        if(marionetteComp.isMarionette()) {
            String controllerUUIDStr = marionetteComp.getControllerUUID();
            if(controllerUUIDStr != null && !controllerUUIDStr.isEmpty()) {
                Entity controller = ((ServerLevel) level).getEntity(UUID.fromString(controllerUUIDStr));
                int controllerSeq = controller instanceof LivingEntity living ? BeyonderData.getSequence(living) : LOTMCraft.NON_BEYONDER_SEQ;
                if(casterSequence < controllerSeq) {
                    marionetteComp.setMarionette(false);
                    marionetteComp.setControllerUUID("");
                    // Freeing a marionette from charm kills it
                    target.kill();
                }
            }
        }
        boolean maliceAuthority = MaliceAuthorityAbility.isActiveFor(target);

        ServerLevel serverLevel = (ServerLevel) level;
        FxHandler.playOnBody(serverLevel, "charm", target);
        UUID linger = FxHandler.playOnBody(serverLevel, "charm_linger", target);

        ServerScheduler.scheduleForDuration(0, 5, 20 * 5, () -> {
           if(!charmed.containsKey(target.getUUID()))
               return;

            if(InteractionHandler.isInteractionPossible(new Location(target.position(), target.level()), "purification", casterSequence)) {
                charmed.remove(target.getUUID());
                FxHandler.cancelOnEntity(serverLevel, linger);
                target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                return;
            }
            if (maliceAuthority) {
                charmed.remove(target.getUUID());
                FxHandler.cancelOnEntity(serverLevel, linger);
                ServerScheduler.scheduleForDuration(0, 1, 20 * 10,
                        () -> forceLookAt(target, entity),
                        () -> {},
                        (ServerLevel) level);
                return;
            }

            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 2, 3, false, false, false));
        }, () -> {
            charmed.remove(target.getUUID());
            FxHandler.cancelOnEntity(serverLevel, linger);
        }, (ServerLevel) level);

        charmed.put(target.getUUID(), entity.getUUID());
        ServerScheduler.scheduleDelayed(20 * 10, () -> {
            onCharmedCooldown.remove(target.getUUID());
            charmed.remove(target.getUUID());
        });
    }

    @SubscribeEvent
    public static void LivingDamageLiving(LivingDamageEvent.Pre event) {
        if(event.getSource().getEntity() == null)
            return;

        Entity damager = event.getSource().getEntity();
        if(!charmed.containsKey(damager.getUUID()) || charmed.get(damager.getUUID()) != event.getEntity().getUUID())
            return;

        charmed.remove(damager.getUUID());
        event.setNewDamage(0);
        if(event.getEntity() instanceof ServerPlayer player) {
            ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.literal("The enemy was charmed and the hit didnt hurt you.").withColor(0xFFf980ff));
            player.connection.send(packet);
        }
    }
    private static void forceLookAt(LivingEntity target, LivingEntity caster) {
        if (!(target instanceof ServerPlayer player)) return;
        if (caster == null || caster.level() != target.level()) return;
        Vec3 direction = caster.getEyePosition().subtract(player.getEyePosition());
        double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        float yaw = (float) (Mth.atan2(direction.z, direction.x) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) -(Mth.atan2(direction.y, horizontal) * (180.0 / Math.PI));
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.setYHeadRot(yaw);
        player.connection.send(new ClientboundPlayerLookAtPacket(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, caster, net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 15);
    }
}
