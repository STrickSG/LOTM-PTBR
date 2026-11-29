package de.jakob.lotm.beyonders.permanentWounds;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.gamerule.ModGameRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.util.RandomSource;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;

import java.util.function.Consumer;

public final class Wounds {
    private Wounds() {
    }

    public static boolean enabled(Level level) {
        return level.getGameRules().getBoolean(ModGameRules.PERMANENT_WOUNDS);
    }

    public static WoundData get(LivingEntity entity) {
        return entity.getData(ModAttachments.WOUNDS);
    }

    public static void update(LivingEntity entity, Consumer<WoundData> change) {
        WoundData copy = get(entity).copy();
        change.accept(copy);
        entity.setData(ModAttachments.WOUNDS, copy);
    }

    public static void inflict(LivingEntity entity, WoundData.Injury injury) {
        update(entity, data -> {
            data.injuries().add(injury);
            data.clampHealth();
        });
    }

    public static boolean treat(LivingEntity entity, float physical, float disease) {
        if (!enabled(entity.level())) return false;
        WoundData data = get(entity);
        if (data.injuries().isEmpty() && data.diseases().isEmpty()) return false;
        RandomSource random = entity.getRandom();
        update(entity, wounds -> {
            List<WoundData.Injury> treated = new ArrayList<>();
            for (WoundData.Injury injury : wounds.injuries()) {
                if (physical <= 0f || injury.kind() == InjuryType.SEVERED) {
                    treated.add(injury);
                    continue;
                }
                WoundData.Injury current = injury.started() ? injury : injury.withStarted();
                float progress = current.healed() + physical / (1f + current.severity().ordinal() * 0.5f);
                if (progress < 1f) treated.add(current.withHealed(progress));
            }
            wounds.injuries().clear();
            wounds.injuries().addAll(treated);
            if (disease > 0f) wounds.diseases().removeIf(illness -> random.nextFloat() < disease);
        });
        return true;
    }

    public static boolean treatTypes(LivingEntity entity, Set<InjuryType> types, float amount) {
        if (!enabled(entity.level())) return false;
        WoundData.Injury worst = null;
        for (WoundData.Injury injury : get(entity).injuries()) {
            if (!types.contains(injury.kind())) continue;
            if (worst == null || injury.severity().ordinal() > worst.severity().ordinal()) worst = injury;
        }
        if (worst == null) return false;
        WoundData.Injury chosen = worst;
        update(entity, wounds -> {
            int index = wounds.injuries().indexOf(chosen);
            if (index < 0) return;
            WoundData.Injury current = chosen.started() ? chosen : chosen.withStarted();
            float progress = current.healed() + amount / (1f + current.severity().ordinal() * 0.5f);
            if (progress >= 1f) wounds.injuries().remove(index);
            else wounds.injuries().set(index, current.withHealed(progress));
        });
        return true;
    }

    public static boolean inflictWithLuck(LivingEntity entity, WoundData.Injury injury, float chance) {
        int luck = entity.getData(ModAttachments.LUCK_COMPONENT).getLuck();
        float adjusted = chance * Math.max(0f, Math.min(2f, 1f - luck / 3000f));
        if (entity.getRandom().nextFloat() >= adjusted) return false;
        inflict(entity, injury);
        return true;
    }

    public static boolean canSeeInternal(String pathway, int sequence, boolean self) {
        if (self) return sequence <= 4;
        return "mother".equals(pathway) && sequence <= 8;
    }

    public static boolean canSeeDiseases(String pathway, int sequence, boolean self) {
        if ("moon".equals(pathway) && sequence <= 9) return true;
        if ("demoness".equals(pathway) && sequence <= 5) return true;
        return !self && "mother".equals(pathway) && sequence <= 8;
    }

    public static boolean canSeeMental(String pathway, int sequence, boolean self) {
        if ("darkness".equals(pathway) && sequence <= 6) return true;
        return "visionary".equals(pathway) && sequence <= 7;
    }
}
