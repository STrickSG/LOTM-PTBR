package de.jakob.lotm.beyonders.abilities.darkness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.DisabledAbilitiesComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.door.*;
import de.jakob.lotm.beyonders.abilities.error.DeceitAbility;
import de.jakob.lotm.beyonders.abilities.visionary.EnvisionPositionAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.DarknessPourEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import de.jakob.lotm.util.LotmText;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DarknessAuthorityAbility extends SelectableAbility {
    private static final List<Slumber> slumbers = new ArrayList<>();
    private static final String SLUMBER_SEAL = "eternal_slumber";
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.02f, 0.01f, 0.04f), 1.6f);

    public DarknessAuthorityAbility(String id) {
        super(id, 20);
        canBeUsedByNPC = false;
        canBeShared = false;
        canBeImitated = false;
        isHoldable(80, 0);
        isHoldable(120, 1);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 12000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.darkness_authority.dissolve",
                "ability.lotmcraft.darkness_authority.destination",
                "ability.lotmcraft.darkness_authority.eternal_slumber"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        switch (abilityIndex) {
            case 0 -> pour(serverLevel, player, false);
            case 1 -> pour(serverLevel, player, true);
            case 2 -> slumber(serverLevel, player);
        }
    }

    private void pour(ServerLevel level, ServerPlayer player, boolean destination) {
        DarknessPourEntity pour = new DarknessPourEntity(level, player.getX(), player.getY(), player.getZ(), player, destination);
        level.addFreshEntity(pour);
        bar(player, (destination ? Component.translatableWithFallback("lotmcraft.text.all_things_meet_their_destination", "All things meet their destination.") : Component.translatableWithFallback("lotmcraft.text.darkness_pours", "Darkness pours.")));
    }

    private void slumber(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 24, 2);
        if (target == null) return;
        Iterator<Slumber> existing = slumbers.iterator();
        boolean lifted = false;
        while (existing.hasNext()) {
            Slumber slumber = existing.next();
            if (!slumber.target.getUUID().equals(target.getUUID())) continue;
            slumber.release();
            existing.remove();
            lifted = true;
        }
        if (lifted) {
            bar(player, Component.translatableWithFallback("lotmcraft.text.eternal_slumber_lifts", "Eternal slumber lifts."));
            return;
        }
        BlockPos center = target.blockPosition();
        List<BlockPos> shell = new ArrayList<>();
        for (int x = -2; x <= 2; x++) {
            for (int y = -1; y <= 3; y++) {
                for (int z = -2; z <= 2; z++) {
                    boolean inside = Math.abs(x) <= 1 && y >= 0 && y <= 2 && Math.abs(z) <= 1;
                    if (inside) continue;
                    shell.add(center.offset(x, y, z));
                }
            }
        }
        Slumber created = new Slumber(level, target, center, shell, level.getGameTime() + 20L * 15);
        slumbers.add(created);
        created.show();
        clearMind(target);
        level.sendParticles(DUST, center.getX() + 0.5, center.getY(), center.getZ() + 0.5, 40, 1.2, 0.2, 1.2, 0.01);
        bar(player, Component.translatableWithFallback("lotmcraft.text.eternal_slumber_takes_them", "Eternal slumber takes them."));
    }

    @SubscribeEvent
    public static void onUse(AbilityUseEvent event) {
        if (!isEscape(event.getEntity(), event.getAbility())) return;
        DarknessPourEntity.releasePull(event.getEntity());
    }

    private static boolean isEscape(LivingEntity caster, Ability ability) {
        if (ability instanceof ExileAbility || ability instanceof BlinkAbility || ability instanceof PlayerTeleportationAbility || ability instanceof TravelersDoorAbility || ability instanceof TeleportationAuthorityAbility || ability instanceof EnvisionPositionAbility || ability instanceof WaypointAbility) return true;
        if (ability instanceof DeceitAbility deceit && deceit.getSelectedAbilityIndex(caster.getUUID()) == 1) return true;
        for (String flag : ability.getInteractionFlags()) {
            if (flag.equals("blink_escape") || flag.equals("escape")) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Iterator<Slumber> iterator = slumbers.iterator();
        while (iterator.hasNext()) {
            Slumber slumber = iterator.next();
            if (slumber.level != level) continue;
            if (slumber.tick()) iterator.remove();
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Slumber slumber : slumbers) slumber.release();
        slumbers.clear();
    }

    private static void clearMind(LivingEntity target) {
        target.removeEffect(ModEffects.MENTAL_PLAGUE);
        target.removeEffect(ModEffects.LOOSING_CONTROL);
        target.removeEffect(ModEffects.FOOLING);
        target.removeEffect(MobEffects.CONFUSION);
        target.getActiveEffects().stream().map(MobEffectInstance::getEffect).toList().forEach(effect -> {
            var key = effect.unwrapKey();
            if (key.isPresent()) {
                String path = key.get().location().getPath();
                if (path.contains("mental") || path.contains("corrupt") || path.contains("frenzy") || path.contains("fool")) {
                    target.removeEffect(effect);
                }
            }
        });
    }

    private static void bar(ServerPlayer player, net.minecraft.network.chat.MutableComponent text) {
        player.connection.send(new ClientboundSetActionBarTextPacket(text.withColor(0xFF3300b5)));
    }

    private static final class Slumber {
        private final ServerLevel level;
        private final LivingEntity target;
        private final BlockPos center;
        private final List<BlockPos> shell;
        private final long until;
        private final boolean noAi;

        private Slumber(ServerLevel level, LivingEntity target, BlockPos center, List<BlockPos> shell, long until) {
            this.level = level;
            this.target = target;
            this.center = center;
            this.shell = shell;
            this.until = until;
            this.noAi = target instanceof Mob mob && mob.isNoAi();
            target.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT).disableAbilityUsageForTime(SLUMBER_SEAL, (int) (until - level.getGameTime()), target);
            if (target instanceof Mob mob) {
                mob.setNoAi(true);
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
        }

        private void show() {
            if (!(target instanceof ServerPlayer player)) return;
            BlockState concrete = Blocks.BLACK_CONCRETE.defaultBlockState();
            for (BlockPos pos : shell) player.connection.send(new ClientboundBlockUpdatePacket(pos, concrete));
        }

        private boolean tick() {
            if (level.getGameTime() >= until || !target.isAlive()) {
                release();
                return true;
            }
            double dx = target.getX() - (center.getX() + 0.5);
            double dz = target.getZ() - (center.getZ() + 0.5);
            if (dx * dx + dz * dz > 2.25 || target.getY() < center.getY() || target.getY() > center.getY() + 2.2) {
                target.teleportTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
                target.setDeltaMovement(Vec3.ZERO);
            }
            target.addEffect(new MobEffectInstance(ModEffects.ASLEEP, 40, 0, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 2, false, false, false));
            clearMind(target);
            if (level.getGameTime() % 40 == 0) show();
            return false;
        }

        private void release() {
            if (target instanceof ServerPlayer player) {
                for (BlockPos pos : shell) player.connection.send(new ClientboundBlockUpdatePacket(level, pos));
            }
            if (target instanceof Mob mob) mob.setNoAi(noAi);
            target.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT).enableAbilityUsage(SLUMBER_SEAL);
            target.removeEffect(ModEffects.ASLEEP);
            target.removeEffect(MobEffects.WEAKNESS);
            target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            target.removeEffect(MobEffects.BLINDNESS);
            target.removeEffect(MobEffects.DARKNESS);
            target.removeEffect(MobEffects.DIG_SLOWDOWN);
        }
    }
}
