package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.beyonders.acting.ActingCapHelper;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class RebootAbility extends SelectableAbility {
    private static final Map<UUID, Snapshot> saved = new HashMap<>();
    private static final Map<UUID, Long> cycleReady = new HashMap<>();
    private static UUID lastSaved;

    private record Snapshot(float health, float sanity, float spirituality, boolean spirit, ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot, List<MobEffectInstance> effects, float maxHealth, float maxSanity, float maxSpirit) {}

    public RebootAbility(String id) {
        super(id, 8);
        canBeCopied = false;
        canBeUsedByNPC = false;
        cannotBeStolen = false;
        canBeReplicated = false;
        canBeShared = false;
        canBeUsedInArtifact = false;
        dynamicSpirituality = new LinkedList<>(List.of(15000f, 10000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 1));
    }

    @Override
    public float getSpiritualityCost() {
        return 15000f;
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        boolean anchor = canAlwaysBeUsed;
        if (BeyonderData.getSequence(entity) <= 0 && "wheel_of_fortune".equals(BeyonderData.getPathway(entity))) canAlwaysBeUsed = true;
        try {
            return super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied);
        } finally {
            canAlwaysBeUsed = anchor;
        }
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.reboot.save",
                "ability.lotmcraft.reboot.save_self",
                "ability.lotmcraft.reboot.reboot"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer caster)) return;
        if (selectedAbility == 1) {
            save(caster, caster);
            return;
        }
        if (selectedAbility != 0 && selectedAbility != 2) {
            AbilityUtil.refund(caster, this);
            return;
        }
        LivingEntity looked = AbilityUtil.getTargetEntity(entity, 24, 2, true, true);
        if (selectedAbility == 0) {
            if (looked == null) {
                AbilityUtil.refund(caster, this);
                AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.fate.needs_target").withColor(0xFFc0f6fc));
                return;
            }
            save(caster, looked);
            return;
        }
        reboot(server, caster, looked != null ? looked : remembered(server, entity));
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
        float maxSanity = target instanceof Player player ? ActingCapHelper.getEffectiveCap(player) : 1f;
        float maxSpirit = target instanceof ServerPlayer savedPlayer ? BeyonderData.getMaxSpirituality(savedPlayer) : 0f;
        saved.put(target.getUUID(), new Snapshot(target.getHealth(), sanity, spirituality, spirit, target.level().dimension(), target.position(), target.getYRot(), target.getXRot(), effects, target.getMaxHealth(), maxSanity, maxSpirit));
        lastSaved = target.getUUID();
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.reboot.saved", target.getName()).withColor(0xFFc0f6fc));
    }

    private void reboot(ServerLevel level, ServerPlayer caster, LivingEntity target) {
        Snapshot snapshot = saved.get(target.getUUID());
        if (target instanceof ServerPlayer player) release(player);
        target = current(target);
        List<MobEffectInstance> harmful = new ArrayList<>();
        for (MobEffectInstance effect : target.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) harmful.add(effect);
        }
        for (MobEffectInstance effect : harmful) target.removeEffect(effect.getEffect());
        target.removeEffect(ModEffects.LOOSING_CONTROL);
        if (snapshot != null) {
            if (target != caster) target = returnTo(target, snapshot);
            boolean full = target.getUUID().equals(caster.getUUID()) && BeyonderData.getSequence(caster) <= 0 && "wheel_of_fortune".equals(BeyonderData.getPathway(caster));
            target.setHealth(Math.min(target.getMaxHealth(), full ? snapshot.maxHealth() : snapshot.health()));
            target.getData(ModAttachments.SANITY_COMPONENT).setSanityAndSync(full ? snapshot.maxSanity() : snapshot.sanity(), target);
            if (target instanceof ServerPlayer player && (full || snapshot.spirit())) {
                float spirit = full ? snapshot.maxSpirit() : snapshot.spirituality();
                BeyonderData.setSpirituality(player, Math.min(BeyonderData.getMaxSpirituality(player), spirit));
            }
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

    private static LivingEntity remembered(ServerLevel level, LivingEntity fallback) {
        LivingEntity found = find(level, lastSaved);
        return found != null ? found : fallback;
    }

    private static LivingEntity find(ServerLevel level, UUID id) {
        if (id == null) return null;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
        if (player != null) return player;
        for (ServerLevel world : level.getServer().getAllLevels()) {
            Entity entity = world.getEntity(id);
            if (entity instanceof LivingEntity living) return living;
        }
        return null;
    }

    private static LivingEntity current(LivingEntity target) {
        if (!(target instanceof ServerPlayer player)) return target;
        ServerPlayer live = player.server.getPlayerList().getPlayer(player.getUUID());
        return live != null ? live : target;
    }

    private static LivingEntity returnTo(LivingEntity target, Snapshot snapshot) {
        if (!(target.level() instanceof ServerLevel level)) return target;
        ServerLevel home = level.getServer().getLevel(snapshot.dimension());
        if (target instanceof ServerPlayer player && home != null && home != player.serverLevel()) {
            player.teleportTo(home, snapshot.pos().x, snapshot.pos().y, snapshot.pos().z, Set.of(), snapshot.yRot(), snapshot.xRot());
            return current(player);
        }
        if (target.level().dimension() == snapshot.dimension() || home == null) {
            target.teleportTo(snapshot.pos().x, snapshot.pos().y, snapshot.pos().z);
            target.setYRot(snapshot.yRot());
            target.setXRot(snapshot.xRot());
        }
        return target;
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

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (BeyonderData.getSequence(player) > 0 || !"wheel_of_fortune".equals(BeyonderData.getPathway(player))) return;
        long now = player.serverLevel().getGameTime();
        if (now < cycleReady.getOrDefault(player.getUUID(), 0L)) return;
        cycleReady.put(player.getUUID(), now + 20L * 60);
        event.setCanceled(true);
        player.setHealth(player.getMaxHealth());
        renew(player);
    }

    private static void renew(ServerPlayer player) {
        Snapshot snapshot = saved.get(player.getUUID());
        float health = snapshot == null ? player.getMaxHealth() : snapshot.maxHealth();
        float sanity = snapshot == null ? ActingCapHelper.getEffectiveCap(player) : snapshot.maxSanity();
        float spirit = snapshot == null ? BeyonderData.getMaxSpirituality(player) : snapshot.maxSpirit();
        release(player);
        if (!(current(player) instanceof ServerPlayer live)) return;
        live.setHealth(Math.max(1f, Math.min(live.getMaxHealth(), health)));
        live.getData(ModAttachments.SANITY_COMPONENT).setSanityAndSync(sanity, live);
        BeyonderData.setSpirituality(live, Math.min(BeyonderData.getMaxSpirituality(live), spirit));
        List<MobEffectInstance> harmful = new ArrayList<>();
        for (MobEffectInstance effect : live.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) harmful.add(effect);
        }
        for (MobEffectInstance effect : harmful) live.removeEffect(effect.getEffect());
        live.removeEffect(ModEffects.LOOSING_CONTROL);
        live.getData(ModAttachments.COOLDOWN_COMPONENT).removeAllCooldowns();
        AbilityCooldownComponent.syncToClient(live);
        MercuryRebootAbility.lift(live);
        live.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT).enableAllAbilities();
        live.resetFallDistance();
        AbilityUtil.sendActionBar(live, Component.translatable("ability.lotmcraft.reboot.cycled").withColor(0xFFc0f6fc));
    }
}
