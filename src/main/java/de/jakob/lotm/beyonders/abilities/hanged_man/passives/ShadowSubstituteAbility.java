package de.jakob.lotm.beyonders.abilities.hanged_man.passives;

import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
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

public class ShadowSubstituteAbility extends PassiveAbility {

    public static final int MAX_CHARGES = 3;
    private static final int RECOVERY = 20 * 90;
    private static final Map<UUID, Integer> PROGRESS = new ConcurrentHashMap<>();

    public ShadowSubstituteAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 3));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        HangedManComponent data = HangedManUtil.data(entity);
        if (data.getShadowCharges() >= MAX_CHARGES) {
            PROGRESS.remove(entity.getUUID());
            return;
        }
        int step = HangedManUtil.isInShadow(entity, 7) ? 10 : 5;
        int progress = PROGRESS.getOrDefault(entity.getUUID(), 0) + step;
        if (progress >= RECOVERY) {
            progress = 0;
            data.setShadowCharges(data.getShadowCharges() + 1);
            data.sync(entity);
            FxHandler.play((ServerLevel) level, "shadow_lurk_exit", entity.position(), FxHandler.bodyScale(entity) * 0.6);
        }
        PROGRESS.put(entity.getUUID(), progress);
    }

    public static boolean substitute(ServerLevel level, LivingEntity entity, float amount) {
        if (!HangedManUtil.isHangedMan(entity, 3) || amount <= entity.getMaxHealth() * 0.2f) return false;
        if (de.jakob.lotm.beyonders.abilities.sun.notarization.decree.Decrees.substitutesForbidden(entity)) return false;
        HangedManComponent data = HangedManUtil.data(entity);
        if (data.getShadowCharges() <= 0) return false;
        data.setShadowCharges(data.getShadowCharges() - 1);
        data.sync(entity);
        FxHandler.play(level, "shadow_substitute", entity.position(), FxHandler.bodyScale(entity));
        level.playSound(null, entity.blockPosition(), SoundEvents.SCULK_SHRIEKER_BREAK, SoundSource.PLAYERS, 1.2f, 0.5f);
        level.playSound(null, entity.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.6f, 0.4f);
        return true;
    }
}
