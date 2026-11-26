package de.jakob.lotm.beyonders.abilities.demoness.mirror;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessStatus;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class MirrorClones {

    public static final String GLASS_TAG = "lotm_mirror_glass";
    private static final int SHEEN_TICKS = 20 * 60 * 60;

    private MirrorClones() {
    }

    public static BeyonderNPCEntity reflection(ServerLevel level, LivingEntity of, String pathway, int sequence, boolean hostile) {
        String skin = of instanceof BeyonderNPCEntity npc ? npc.getSkinName() : "";
        BeyonderNPCEntity clone = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, hostile, skin, pathway, sequence, false, false);
        if (of instanceof Player player) clone.setTargetPlayerUUID(player.getUUID());
        clone.setCustomName(of.getName());
        clone.setCustomNameVisible(true);
        clone.setQuestId("");
        clone.setShouldDrop(false);
        clone.getPersistentData().putBoolean("Initialized", true);
        markGlass(clone);
        return clone;
    }

    public static void markGlass(Entity entity) {
        entity.getPersistentData().putBoolean(GLASS_TAG, true);
    }

    public static boolean isGlass(Entity entity) {
        return entity.getPersistentData().getBoolean(GLASS_TAG);
    }

    /** Call after the clone was added to the level so trackers learn about its sheen. */
    public static void shine(LivingEntity entity) {
        DemonessStatus.set(entity, DemonessStatus.Kind.MIRROR_GLASS, SHEEN_TICKS, 0);
    }

    public static void shatter(ServerLevel level, Vec3 at, float size) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), at.x, at.y, at.z,
                (int) (40 * size), 0.35 * size, 0.6 * size, 0.35 * size, 0.15);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, (int) (8 * size), 0.3 * size, 0.5 * size, 0.3 * size, 0.05);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.4f, 0.7f);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.1f, 0.6f);
    }

    public static void dismiss(LivingEntity entity) {
        if (entity.level() instanceof ServerLevel level) shatter(level, entity.position().add(0, entity.getBbHeight() * 0.5, 0), entity.getBbHeight() / 1.8f);
        entity.discard();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (event.isCanceled() || !isGlass(entity) || !(entity.level() instanceof ServerLevel level)) return;
        shatter(level, entity.position().add(0, entity.getBbHeight() * 0.5, 0), entity.getBbHeight() / 1.8f);
        entity.discard();
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (isGlass(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExperience(LivingExperienceDropEvent event) {
        if (isGlass(event.getEntity())) event.setCanceled(true);
    }
}
