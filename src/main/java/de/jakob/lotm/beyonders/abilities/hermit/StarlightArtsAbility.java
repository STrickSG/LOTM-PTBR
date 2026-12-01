package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class StarlightArtsAbility extends SelectableAbility {

    private static final int BRIDGE_LENGTH = 24;
    private static final int MAX_LIGHTS = 5;
    private static final int LIGHT_TICKS = 20 * 60 * 5;

    private final Map<UUID, Deque<StarEntity>> lights = new HashMap<>();

    public StarlightArtsAbility(String id) {
        super(id, 1f);
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInCharm = false;
        canBeUsedInArtifact = false;
        canBeUsedByNPC = false;
        doesNotIncreaseDigestion = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 25;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.starlight_arts.bridge", "ability.lotmcraft.starlight_arts.illumination"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        List<StarEntity> star = StarRefinementAbility.take(entity, 1);
        if (star.isEmpty()) {
            if (entity instanceof Player player) AbilityUtil.refund(player, this);
            return;
        }
        if (index == 0) bridge(serverLevel, entity, star.get(0));
        else illuminate(serverLevel, entity, star.get(0));
    }

    private void bridge(ServerLevel level, LivingEntity entity, StarEntity star) {
        List<BlockPos> path = new ArrayList<>();
        BlockPos feet = BlockPos.containing(entity.position()).below();
        if (entity.isShiftKeyDown()) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) path.add(feet.offset(dx, 0, dz));
        } else {
            Vec3 look = entity.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
            double slope = Math.max(-0.7, Math.min(0.7, look.y));
            Set<BlockPos> ordered = new LinkedHashSet<>();
            Vec3 side = new Vec3(-flat.z, 0, flat.x);
            for (double d = 1; d <= BRIDGE_LENGTH; d += 0.5) {
                Vec3 p = entity.position().add(flat.scale(d)).add(0, slope * d - 0.5, 0);
                ordered.add(BlockPos.containing(p));
                ordered.add(BlockPos.containing(p.add(side.scale(0.9))));
            }
            path.addAll(ordered);
        }
        Vec3 end = Vec3.atCenterOf(path.get(path.size() - 1));
        star.launch(end.add(0, 1, 0), 0.5, s -> {
            FxHandler.play(level, "hermit_star_fade", s.position(), 0.6);
            s.discard();
        });
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 1.4f);
        BlockState starlight = ModBlocks.STARLIGHT.get().defaultBlockState();
        for (int i = 0; i < path.size(); i++) {
            BlockPos pos = path.get(i);
            int delay = entity.isShiftKeyDown() ? 0 : i / 2;
            ServerScheduler.scheduleDelayed(delay, () -> {
                if (!level.getBlockState(pos).canBeReplaced()) return;
                level.setBlock(pos, starlight, 3);
                if (pos.hashCode() % 3 == 0) level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.PLAYERS, 0.4f, 1.6f);
            }, level);
        }
    }

    private void illuminate(ServerLevel level, LivingEntity entity, StarEntity star) {
        Vec3 at = AbilityUtil.getTargetLocation(entity, 24, 1.5f);
        Vec3 back = at.subtract(entity.getLookAngle().scale(0.8));
        Deque<StarEntity> mine = lights.computeIfAbsent(entity.getUUID(), k -> new ArrayDeque<>());
        mine.removeIf(s -> !s.isAlive());
        while (mine.size() >= MAX_LIGHTS) {
            StarEntity old = mine.pollFirst();
            if (old != null) {
                FxHandler.play(level, "hermit_star_fade", old.position(), 0.5);
                old.discard();
            }
        }
        mine.addLast(star);
        star.launch(back, 0.6, s -> {
            s.hang(LIGHT_TICKS);
            FxHandler.play(level, "hermit_star_form", s.position(), 0.6);
            level.playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.8f);
        });
    }
}
