package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TrinityAbility extends ToggleAbility {

    private static final int REGROW = 20 * 300;
    private static final Map<UUID, Integer> REGROWTH = new ConcurrentHashMap<>();

    public TrinityAbility(String id) {
        super(id);
        clientTicks = false;
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeImitated = false;
    }

    public static boolean isActive(LivingEntity entity) {
        return LOTMCraft.abilityHandler.getById("trinity_ability") instanceof TrinityAbility trinity && trinity.isActiveForEntity(entity);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2f;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        HangedManComponent data = HangedManUtil.data(entity);
        data.setTrinity(true);
        data.sync(entity);
        FxHandler.play(serverLevel, "trinity_sprout", entity.position(), FxHandler.bodyScale(entity));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.5f, 0.4f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_TENDRIL_CLICKS, SoundSource.PLAYERS, 1.5f, 0.6f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        HangedManComponent data = HangedManUtil.data(entity);
        if (data.getTrinityHeads() >= 2) {
            REGROWTH.remove(entity.getUUID());
            return;
        }
        int progress = REGROWTH.getOrDefault(entity.getUUID(), 0) + tickRate;
        if (progress >= REGROW && HangedManUtil.consumeReserve(entity, 40)) {
            progress = 0;
            data.setTrinityHeads(data.getTrinityHeads() + 1);
            data.sync(entity);
            FxHandler.play((ServerLevel) level, "trinity_sprout", entity.position(), FxHandler.bodyScale(entity));
        }
        REGROWTH.put(entity.getUUID(), Math.min(progress, REGROW));
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        HangedManComponent data = HangedManUtil.data(entity);
        if (!data.hasTrinity()) return;
        data.setTrinity(false);
        data.sync(entity);
        FxHandler.play(serverLevel, "flesh_shape", entity.position(), FxHandler.bodyScale(entity));
    }

    public static boolean sever(ServerLevel level, LivingEntity entity) {
        HangedManComponent data = HangedManUtil.data(entity);
        if (!data.hasTrinity() || data.getTrinityHeads() <= 0) return false;
        data.setTrinityHeads(data.getTrinityHeads() - 1);
        data.sync(entity);
        entity.setHealth(entity.getMaxHealth());
        FxHandler.play(level, "trinity_sever", entity.position(), FxHandler.bodyScale(entity));
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_DEATH, SoundSource.PLAYERS, 0.8f, 1.4f);
        level.playSound(null, entity.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 2f, 0.3f);
        return true;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity) && NPCAI.health(entity) < 0.5f;
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return NPCAI.inDanger(entity) ? 4f : 2f;
    }
}
