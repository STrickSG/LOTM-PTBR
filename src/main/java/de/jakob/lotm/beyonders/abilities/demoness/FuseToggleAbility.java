package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessStatus;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorClones;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class FuseToggleAbility extends ToggleAbility {

    public static final String ID = "mirror_fuse_ability";

    public FuseToggleAbility(String id) {
        super(id);
        tickRate = 20;
        shouldBeHidden = true;
        canBeCopied = false;
        canBeImitated = false;
        canBeReplicated = false;
        canBeShared = false;
        canBeUsedInArtifact = false;
        hasOptimalDistance = false;
    }

    @Nullable
    public static FuseToggleAbility get() {
        return LOTMCraft.abilityHandler != null && LOTMCraft.abilityHandler.getById(ID) instanceof FuseToggleAbility toggle ? toggle : null;
    }

    public static boolean isFused(LivingEntity entity) {
        FuseToggleAbility toggle = get();
        return toggle != null && toggle.isActiveForEntity(entity);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1000;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        DemonessStatus.set(entity, DemonessStatus.Kind.FUSE, 20 * 60 * 60, 0);
        MirrorClones.shatter(serverLevel, entity.position().add(0, 1, 0), 1.5f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5f, 0.6f);
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_owner.fused");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        serverLevel.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + 1, entity.getZ(), 3, 0.4, 0.6, 0.4, 0.01);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        DemonessStatus.clear(entity, DemonessStatus.Kind.FUSE);
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_owner.unfused");
    }

    public void breakFusion(ServerLevel level, LivingEntity entity) {
        forceCancel(level, entity);
        MirrorClones.shatter(level, entity.position().add(0, 1, 0), 2f);
        entity.hurt(level.damageSources().magic(), entity.getMaxHealth() * 0.2f);
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_owner.fusion_broken");
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!isFused(event.getEntity())) return;
        event.setCanceled(true);
        if (event.getEntity().level() instanceof ServerLevel level) {
            level.playSound(null, event.getEntity().blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.8f, 1.5f);
        }
    }
}
