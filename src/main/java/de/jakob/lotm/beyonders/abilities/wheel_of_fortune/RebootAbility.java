package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.EntityControllingComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.ParasitationComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.error.ParasitationAbility;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class RebootAbility extends SelectableAbility {
    private static final Map<UUID, Snapshot> saved = new HashMap<>();

    private record Snapshot(float health, float sanity, float spirituality, boolean spirit, ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot, List<MobEffectInstance> effects) {}

    public RebootAbility(String id) {
        super(id, 8);
        canBeShared = false;
        canBeUsedByNPC = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 1));
    }

    @Override
    public float getSpiritualityCost() {
        return 1600;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.reboot.save",
                "ability.lotmcraft.reboot.reboot"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer caster)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 24, 2, true, true);
        if (target == null) target = entity;
        if (selectedAbility == 0) save(caster, target);
        else reboot(server, caster, target);
    }

    private void save(ServerPlayer caster, LivingEntity target) {
        float spirituality = 0;
        boolean spirit = target instanceof ServerPlayer;
        if (spirit) spirituality = BeyonderData.getSpirituality(target);
        List<MobEffectInstance> effects = new ArrayList<>();
        for (MobEffectInstance effect : target.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) continue;
            effects.add(new MobEffectInstance(effect));
        }
        float sanity = target.getData(ModAttachments.SANITY_COMPONENT).getSanity();
        saved.put(target.getUUID(), new Snapshot(target.getHealth(), sanity, spirituality, spirit, target.level().dimension(), target.position(), target.getYRot(), target.getXRot(), effects));
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.reboot.saved", target.getName()).withColor(0xFFc0f6fc));
    }

    private void reboot(ServerLevel level, ServerPlayer caster, LivingEntity target) {
        Snapshot snapshot = saved.get(target.getUUID());
        if (target instanceof ServerPlayer player) release(player);
        List<MobEffectInstance> harmful = new ArrayList<>();
        for (MobEffectInstance effect : target.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) harmful.add(effect);
        }
        for (MobEffectInstance effect : harmful) target.removeEffect(effect.getEffect());
        target.removeEffect(ModEffects.LOOSING_CONTROL);
        if (snapshot != null) {
            if (target != caster) {
                ServerLevel home = level.getServer().getLevel(snapshot.dimension());
                if (home != null && target instanceof ServerPlayer player && home != player.serverLevel()) {
                    player.teleportTo(home, snapshot.pos().x, snapshot.pos().y, snapshot.pos().z, Set.of(), snapshot.yRot(), snapshot.xRot());
                } else {
                    target.teleportTo(snapshot.pos().x, snapshot.pos().y, snapshot.pos().z);
                    target.setYRot(snapshot.yRot());
                    target.setXRot(snapshot.xRot());
                }
            }
            target.setHealth(Math.min(target.getMaxHealth(), snapshot.health()));
            target.getData(ModAttachments.SANITY_COMPONENT).setSanityAndSync(snapshot.sanity(), target);
            if (snapshot.spirit() && target instanceof ServerPlayer player) BeyonderData.setSpirituality(player, snapshot.spirituality());
            target.removeAllEffects();
            for (MobEffectInstance effect : snapshot.effects()) target.addEffect(new MobEffectInstance(effect));
        }
        target.getData(ModAttachments.COOLDOWN_COMPONENT).removeAllCooldowns();
        AbilityCooldownComponent.syncToClient(target);
        if (target instanceof ServerPlayer player) MercuryRebootAbility.lift(player);
        target.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT).enableAllAbilities();
        caster.addEffect(new MobEffectInstance(ModEffects.CONCEALMENT, 20 * 60 * 3, 8, false, false, true));
        AbilityUtil.sendActionBar(caster, Component.translatable(snapshot == null ? "ability.lotmcraft.reboot.cleared" : "ability.lotmcraft.reboot.restored", target.getName()).withColor(0xFFc0f6fc));
    }

    private static void release(ServerPlayer player) {
        ParasitationAbility.expel(player.serverLevel(), player);
        ParasitationComponent host = player.getData(ModAttachments.PARASITE_COMPONENT);
        if (host.isParasited() && host.getParasiteUUID() != null) {
            ServerPlayer parasite = player.server.getPlayerList().getPlayer(host.getParasiteUUID());
            if (parasite != null) ParasitationAbility.expel(parasite.serverLevel(), parasite);
            host.setParasited(false);
            host.setParasiteUUID(null);
        }
        EntityControllingComponent control = player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
        if (control.isControlling()) ControllingUtils.cancel(player, 0, true, false);
        if (control.isControlled()) {
            UUID ownerId = control.getControllingPlayerUUID();
            ServerPlayer owner = ownerId == null ? null : player.server.getPlayerList().getPlayer(ownerId);
            if (owner != null) ControllingUtils.cancel(owner, 0, false, false);
            control.setControlled(false);
            control.setControllingPlayerUUID(null);
            if (player.isSpectator()) player.setGameMode(GameType.SURVIVAL);
        }
    }
}
