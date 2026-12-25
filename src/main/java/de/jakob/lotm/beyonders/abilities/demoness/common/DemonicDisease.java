package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.permanentWounds.DiseaseHandler;
import de.jakob.lotm.beyonders.permanentWounds.DiseaseType;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class DemonicDisease {
    private static final Set<String> STURDY = Set.of("twilight_giant", "red_priest", "tyrant", "sun", "mother", "abyss");
    private static final Map<UUID, Integer> STAGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> FROZEN = EntityCleanup.track(new ConcurrentHashMap<>());

    private DemonicDisease() {
    }

    public static boolean usesWounds(LivingEntity target) {
        return target instanceof ServerPlayer player && Wounds.enabled(player.level());
    }

    public static boolean infected(ServerPlayer player) {
        return disease(player) != null;
    }

    private static WoundData.Disease disease(ServerPlayer player) {
        return find(player, DiseaseType.DEMONIC_DISEASE);
    }

    private static WoundData.Disease find(ServerPlayer player, DiseaseType type) {
        for (WoundData.Disease disease : Wounds.get(player).diseases()) {
            if (disease.type().equals(type.id())) return disease;
        }
        return null;
    }

    private static final WoundData.Organ[] ROT_ORDER = {WoundData.Organ.STOMACH, WoundData.Organ.LIVER, WoundData.Organ.KIDNEYS,
            WoundData.Organ.LUNGS, WoundData.Organ.HEART, WoundData.Organ.BRAIN};
    private static final Map<UUID, Integer> ROT_STAGE = new ConcurrentHashMap<>();

    public static void infectRot(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || find(player, DiseaseType.FLESH_ROT) != null) return;
        if (DiseaseHandler.infect(player, DiseaseType.FLESH_ROT, WoundData.Severity.SEVERE, 1f)) ROT_STAGE.remove(player.getUUID());
    }

    public static boolean cureRot(LivingEntity target) {
        if (!(target instanceof ServerPlayer player) || find(player, DiseaseType.FLESH_ROT) == null) return false;
        Wounds.update(player, data -> data.diseases().removeIf(disease -> disease.type().equals(DiseaseType.FLESH_ROT.id())));
        ROT_STAGE.remove(player.getUUID());
        return true;
    }

    private static void tickRot(ServerPlayer player) {
        WoundData.Disease rot = find(player, DiseaseType.FLESH_ROT);
        if (rot == null) {
            ROT_STAGE.remove(player.getUUID());
            return;
        }
        if (burnedAway(player)) {
            cureRot(player);
            return;
        }
        if (!rot.active()) return;
        int elapsed = -rot.incubation();
        if (elapsed < 10) return;
        int stage = ROT_STAGE.getOrDefault(player.getUUID(), 0);
        int reached = Math.min(ROT_ORDER.length, 1 + (elapsed - 10) / 8);
        while (stage < reached) {
            Wounds.inflict(player, WoundData.Injury.create("organ_rupture", null, ROT_ORDER[stage], WoundData.Severity.SEVERE));
            stage++;
        }
        if (elapsed >= 60 && stage <= ROT_ORDER.length) {
            for (WoundData.Organ organ : ROT_ORDER) Wounds.inflict(player, WoundData.Injury.create("organ_rupture", null, organ, WoundData.Severity.CRITICAL));
            stage = ROT_ORDER.length + 1;
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.plague.flesh_failing").withColor(DemonessUtil.PLAGUE_COLOR));
        }
        ROT_STAGE.put(player.getUUID(), stage);
        if (elapsed % 2 == 0) {
            player.invulnerableTime = 0;
            player.hurt(player.serverLevel().damageSources().magic(), elapsed >= 60 ? 4f : 1.5f);
        }
    }

    public static void infect(ServerPlayer player, LivingEntity caster) {
        if (player.isCreative() || player.isSpectator() || infected(player)) return;
        if (!DiseaseHandler.infect(player, DiseaseType.DEMONIC_DISEASE, WoundData.Severity.MODERATE, 1f)) return;
        STAGE.remove(player.getUUID());
        if (DemonessUtil.isDemoness(player, 5)) {
            DemonessUtil.msg(player, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.disease.felt", caster.getName());
        }
    }

    public static boolean cure(LivingEntity target) {
        if (!(target instanceof ServerPlayer player) || !infected(player)) return false;
        Wounds.update(player, data -> data.diseases().removeIf(disease -> disease.type().equals(DiseaseType.DEMONIC_DISEASE.id())));
        STAGE.remove(player.getUUID());
        return true;
    }

    public static boolean frozen(LivingEntity target) {
        if (Frostbite.stacks(target) > 0) return true;
        Long until = FROZEN.get(target.getUUID());
        return until != null && until > target.level().getGameTime();
    }

    public static boolean burnedAway(LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level)) return false;
        Location location = new Location(target.position(), level);
        if (InteractionHandler.isInteractionPossible(location, "freezing")) {
            FROZEN.put(target.getUUID(), level.getGameTime() + 20 * 30);
        }
        if (InteractionHandler.isInteractionPossible(location, "wind")) return true;
        if (frozen(target)) return false;
        if (target.isOnFire() || BlackFlame.isBurning(target) || InteractionHandler.isInteractionPossible(location, "burning")) return true;
        BlockPos feet = target.blockPosition();
        return level.getBlockState(feet).is(BlockTags.FIRE) || level.getBlockState(feet).is(Blocks.LAVA);
    }

    private static float fortitude(ServerPlayer player) {
        float factor = STURDY.contains(BeyonderData.getPathway(player)) ? 1.5f : 1f;
        if (BeyonderData.isBeyonder(player)) factor *= 1 + (9 - Math.min(9, BeyonderData.getSequence(player))) * 0.05f;
        return factor;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || !Wounds.enabled(player.level())) return;
        tickRot(player);
        WoundData.Disease disease = disease(player);
        if (disease == null) {
            STAGE.remove(player.getUUID());
            return;
        }
        ServerLevel level = player.serverLevel();
        if (burnedAway(player)) {
            cure(player);
            level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1, player.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
            return;
        }
        if (!disease.active()) return;
        int elapsed = -disease.incubation();
        float factor = fortitude(player);
        int seed = Math.abs(player.getUUID().hashCode());
        int lungs = Math.round((20 + seed % 11) * factor);
        int collapse = Math.round((120 + seed % 61) * factor);
        int stage = STAGE.getOrDefault(player.getUUID(), 0);
        if (elapsed >= collapse) {
            WoundData.Organ organ = seed % 2 == 0 ? WoundData.Organ.HEART : WoundData.Organ.BRAIN;
            if (stage < 2) {
                STAGE.put(player.getUUID(), 2);
                Wounds.inflict(player, WoundData.Injury.create("organ_rupture", null, organ, WoundData.Severity.CRITICAL));
                AbilityUtil.sendActionBar(player, Component.translatable(organ == WoundData.Organ.HEART ? "ability.lotmcraft.disease.cardiac_arrest" : "ability.lotmcraft.disease.aneurysm")
                        .withColor(DemonessUtil.PLAGUE_COLOR));
            }
            if (elapsed % 2 == 0) {
                player.invulnerableTime = 0;
                player.hurt(level.damageSources().magic(), 3f / factor);
            }
        } else if (elapsed >= lungs) {
            if (stage < 1) {
                STAGE.put(player.getUUID(), 1);
                Wounds.inflict(player, WoundData.Injury.create("organ_puncture", null, WoundData.Organ.LUNGS, WoundData.Severity.SEVERE));
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.disease.lungs").withColor(DemonessUtil.PLAGUE_COLOR));
            }
            if (elapsed % 5 == 0) {
                player.invulnerableTime = 0;
                player.hurt(level.damageSources().magic(), 1f / factor);
            }
        }
    }
}
