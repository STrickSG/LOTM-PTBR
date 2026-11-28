package de.jakob.lotm.util.helper;

import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.death.passives.AbsoluteDeathAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.LawAbility;
import de.jakob.lotm.gamerule.ModGameRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.ArrayList;
import java.util.function.Consumer;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ReviveHelper {

    private ReviveHelper() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRevived(LivingDeathEvent event) {
        if (event.getEntity().getHealth() > 0f) event.setCanceled(true);
    }

    public static void init() {}

    public enum EffectClear { NONE, HARMFUL, ALL }

    public record Destination(ServerLevel level, Vec3 pos) {}

    // Options
    public static final class ReviveOptions {
        private boolean blockedByAbsoluteDeath = true;
        private boolean blockedBySolace = true;
        private boolean dropItems = false;
        private float healthFraction = 1.0f;
        private boolean clearFire = true;
        private boolean resetFall = true;
        private boolean restoreAir = false;
        private EffectClear effectClear = EffectClear.NONE;
        private int protectionTicks = 0;
        private Destination destination = null;
        private Consumer<LivingEntity> onRevive = null;

        public static ReviveOptions create() { return new ReviveOptions(); }

        public ReviveOptions blockedByAbsoluteDeath(boolean v) { this.blockedByAbsoluteDeath = v; return this; }
        public ReviveOptions blockedBySolace(boolean v) { this.blockedBySolace = v; return this; }
        public ReviveOptions dropItems(boolean v) { this.dropItems = v; return this; }
        public ReviveOptions health(float fraction) { this.healthFraction = fraction; return this; }
        public ReviveOptions clearFire(boolean v) { this.clearFire = v; return this; }
        public ReviveOptions resetFall(boolean v) { this.resetFall = v; return this; }
        public ReviveOptions restoreAir(boolean v) { this.restoreAir = v; return this; }
        public ReviveOptions clearEffects(EffectClear mode) { this.effectClear = mode; return this; }
        public ReviveOptions protection(int ticks) { this.protectionTicks = ticks; return this; }
        public ReviveOptions teleportTo(ServerLevel level, double x, double y, double z) {
            this.destination = new Destination(level, new Vec3(x, y, z));
            return this;
        }
        public ReviveOptions teleportTo(ServerLevel level, Vec3 pos) {
            this.destination = new Destination(level, pos);
            return this;
        }
        public ReviveOptions onRevive(Consumer<LivingEntity> callback) { this.onRevive = callback; return this; }
    }

    // True if something (Solace / Absolute Death, depending on options) prevents this revive.
    public static boolean isBlocked(LivingEntity entity, ReviveOptions o) {
        if (entity == null) return true;
        if (o.blockedBySolace && LawAbility.SOLACE_KILLED.contains(entity.getUUID())) return true;
        return o.blockedByAbsoluteDeath && AbsoluteDeathAbility.isEffectedByAbsoluteDeath(entity);
    }
    public static boolean shouldDropItems(ServerLevel level, ReviveOptions o) {
        return o.dropItems && !level.getGameRules().getBoolean(ModGameRules.LOTM_REVIVE_NO_ITEM_DROPS);
    }
    public static boolean tryRevive(LivingDeathEvent event, ReviveOptions o) {
        if (!revive(event.getEntity(), o)) return false;
        event.setCanceled(true);
        return true;
    }
    public static boolean revive(LivingEntity entity, ReviveOptions o) {
        if (!(entity.level() instanceof ServerLevel level)) return false;
        if (isBlocked(entity, o)) return false;

        // Drop first so items land where the entity died, not at the destination
        if (entity instanceof ServerPlayer player && shouldDropItems(level, o)) player.getInventory().dropAll();
        // Reset death state so teleporting works
        entity.deathTime = 0;
        entity.hurtTime = 0;
        entity.invulnerableTime = 0;
        entity.setHealth(Math.max(1f, entity.getMaxHealth() * o.healthFraction));
        if (entity.hasData(ModAttachments.WOUNDS)) {
            Wounds.update(entity, wounds -> {
                for (WoundData.BodyPart part : WoundData.BodyPart.values()) wounds.setHealth(part, Math.max(wounds.health(part), o.healthFraction));
                wounds.clampHealth();
            });
        }
        if (o.clearFire) entity.clearFire();
        if (o.resetFall) entity.fallDistance = 0;
        if (o.restoreAir) entity.setAirSupply(entity.getMaxAirSupply());
        switch (o.effectClear) {
            case ALL -> entity.removeAllEffects();
            case HARMFUL -> {
                for (MobEffectInstance e : new ArrayList<>(entity.getActiveEffects())) {
                    if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                        entity.removeEffect(e.getEffect());
                    }
                }
            }
            case NONE -> {}
        }
        if (o.protectionTicks > 0) entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, o.protectionTicks, 4, false, false, false));
        if (o.destination != null) teleport(entity, o.destination);
        if (o.onRevive != null) o.onRevive.accept(entity);
        return true;
    }

    private static void teleport(LivingEntity entity, Destination d) {
        Vec3 p = d.pos();
        if (entity instanceof ServerPlayer player) {
            player.teleportTo(d.level(), p.x, p.y, p.z, player.getYRot(), player.getXRot());
        } else if (entity.level() == d.level()) {
            entity.teleportTo(p.x, p.y, p.z);
        }
    }
}