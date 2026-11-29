package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.network.packets.toClient.RigidLockPacket;
import de.jakob.lotm.network.PacketHandler;
import net.minecraft.world.effect.MobEffectInstance;
import de.jakob.lotm.beyonders.abilities.demoness.common.Enthrallment;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.DisabledAbilitiesComponent;
import de.jakob.lotm.attachments.MarionetteComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.demoness.common.CharmStacks;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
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

public class CharmGazeAbility extends Ability {


    public CharmGazeAbility(String id) {
        super(id, 2, "charm");
        optimalDistance = 8.0f;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 2, 2, 2));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2500f, 1000f, 750f, 360f, 280f, 200f, 150f, 100f, 40f, 40f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 5));
    }

    @Override
    public float getSpiritualityCost() {
        return 40;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 15, 1.5f);
        if (target == null) {
            DemonessUtil.msg(entity, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.charm.no_target");
            return;
        }
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        if (VisionaryHandler.shouldFailAndTrigger(sequence, entity, target, this)) return;
        if (de.jakob.lotm.beyonders.abilities.sun.passives.HorrorImmunityAbility.blocks(entity, target, sequence)) return;

        CharmStacks.Result result = CharmStacks.charm(entity, target, sequence, true, sequence > 3);
        if (result == CharmStacks.Result.CHARMED) {
            CharmStacks.charm(entity, target, sequence, false, false);
            if (CharmAbility.mythical(entity)) CharmStacks.charm(entity, target, sequence, false, false);
            if (sequence <= 4) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 10, false, false, false));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 10, false, false, false));
                target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 20, 10, false, false, false));
                target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
                target.hurtMarked = true;
                if (target instanceof ServerPlayer stunned) PacketHandler.sendToPlayer(stunned, new RigidLockPacket(20));
            }
        }
        switch (result) {
            case TOO_STRONG -> DemonessUtil.msg(entity, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.charm.too_strong");
            case SLID_OFF -> {
                DemonessUtil.msg(entity, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.charm.slid_off", Math.round(CharmStacks.failureChance(target, sequence) * 100));
                serverLevel.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.8f, 0.6f);
                serverLevel.sendParticles(ParticleTypes.SMOKE, target.getX(), target.getEyeY() + 0.3, target.getZ(), 6, 0.2, 0.1, 0.2, 0.01);
            }
            case ENTHRALLED -> {
                CharmAbility.getCharmed().remove(target.getUUID());
                DemonessUtil.msg(entity, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.charm.enthralled", target.getName());
            }
            case CHARMED -> {
                int stacks = CharmStacks.stacks(target);
                CharmAbility.getCharmed().put(target.getUUID(), entity.getUUID());
                Enthrallment.tryEnthrall(entity, target, sequence, CharmAbility.cap(sequence));
                if (sequence <= 3) CharmStacks.cursePleasure(target, 20 * 20);
                overpowerControl(serverLevel, entity, target, sequence, stacks);
                DemonessUtil.msg(entity, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.charm.stacks", target.getName(), stacks, stacks * 10);
                if (target instanceof ServerPlayer victim) DemonessUtil.msg(victim, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.charm.felt", stacks);
            }
        }
    }

    private static void overpowerControl(ServerLevel level, LivingEntity caster, LivingEntity target, int sequence, int stacks) {
        if (target instanceof Mob mob && stacks >= 3) mob.setTarget(null);
        DisabledAbilitiesComponent disabled = target.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
        if (disabled.isAbilityUsageDisabled() && (!BeyonderData.isBeyonder(target) || sequence <= BeyonderData.getSequence(target))) {
            disabled.enableAbilityUsage("battle_hypnosis_disable_beyonder_powers");
            disabled.enableAbilityUsage("battle_hypnosis_freeze");
            target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        }
        if (stacks < 5) return;
        if (target instanceof BeyonderNPCEntity npc && npc.isPuppetWarrior() && SubordinateUtils.isSubordinate(target)) {
            SubordinateUtils.release(target);
        }
        MarionetteComponent marionette = target.getData(ModAttachments.MARIONETTE_COMPONENT.get());
        String controllerId = marionette.getControllerUUID();
        if (marionette.isMarionette() && controllerId != null && !controllerId.isEmpty()) {
            Entity controller = level.getEntity(UUID.fromString(controllerId));
            int controllerSeq = controller instanceof LivingEntity living ? BeyonderData.getSequence(living) : LOTMCraft.NON_BEYONDER_SEQ;
            if (sequence < controllerSeq) {
                marionette.setMarionette(false);
                marionette.setControllerUUID("");
                target.kill();
            }
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 15);
    }
}
