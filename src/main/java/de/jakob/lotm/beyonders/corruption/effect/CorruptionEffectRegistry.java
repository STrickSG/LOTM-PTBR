package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.abyss.AbyssMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.abyss.AbyssMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.abyss.AbyssNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.cosmos.CosmosMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.darkness.DarknessMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.darkness.DarknessMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.darkness.DarknessNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.death.DeathMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.death.DeathMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.death.DeathNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.demoness.DemonessMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.demoness.DemonessMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.demoness.DemonessNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.door.DoorMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.door.DoorMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.door.DoorNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.error.ErrorMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.error.ErrorNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.error.ErrorMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.fool.FoolMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.fool.FoolMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.fool.FoolNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.hanged_man.HangedManMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.hanged_man.HangedManMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.hanged_man.HangedManNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.justiciar.JusticiarMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.justiciar.JusticiarMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.justiciar.JusticiarNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.moon.MoonMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.moon.MoonMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.moon.MoonNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.mother.MotherMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.mother.MotherMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.mother.MotherNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.red_priest.RedPriestMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.red_priest.RedPriestNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.sun.SunMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.sun.SunMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.sun.SunNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.twilight_giant.TwilightGiantMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.twilight_giant.TwilightGiantNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.tyrant.TyrantMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.tyrant.TyrantMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.tyrant.TyrantNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.visonary.VisionaryMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.visonary.VisionaryMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.visonary.VisionaryNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.wheel_of_fortune.WheelOfFortuneMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.wheel_of_fortune.WheelOfFortuneMinorEffects;
import de.jakob.lotm.beyonders.corruption.effect.wheel_of_fortune.WheelOfFortuneNormalEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CorruptionEffectRegistry {
    private static final Map<String, List<CorruptionEffectProvider>> PROVIDERS = new HashMap<>();

    static {
        register(new CosmosMinorEffects());
        register(new DarknessMinorEffects());
        register(new DarknessNormalEffects());
        register(new DarknessMajorEffects());
        register(new DeathMinorEffects());
        register(new DeathNormalEffects());
        register(new DeathMajorEffects());
        register(new FoolMinorEffects());
        register(new FoolNormalEffects());
        register(new FoolMajorEffects());
        register(new DoorMinorEffects());
        register(new DoorNormalEffects());
        register(new DoorMajorEffects());
        register(new TyrantMinorEffects());
        register(new TyrantNormalEffects());
        register(new TyrantMajorEffects());
        register(new AbyssMinorEffects());
        register(new AbyssNormalEffects());
        register(new AbyssMajorEffects());
        register(new ErrorMinorEffects());
        register(new ErrorNormalEffects());
        register(new ErrorMajorEffects());
        register(new VisionaryMinorEffects());
        register(new VisionaryNormalEffects());
        register(new VisionaryMajorEffects());
        register(new SunMinorEffects());
        register(new SunNormalEffects());
        register(new SunMajorEffects());
        register(new DemonessMinorEffects());
        register(new DemonessNormalEffects());
        register(new DemonessMajorEffects());
        register(new RedPriestMinorEffects());
        register(new RedPriestNormalEffects());
        register(new TwilightGiantMinorEffects());
        register(new TwilightGiantNormalEffects());
        register(new WheelOfFortuneMinorEffects());
        register(new WheelOfFortuneMinorEffects());
        register(new WheelOfFortuneNormalEffects());
        register(new WheelOfFortuneMajorEffects());
        register(new MotherMinorEffects());
        register(new MotherNormalEffects());
        register(new MotherMajorEffects());
        register(new JusticiarMinorEffects());
        register(new JusticiarNormalEffects());
        register(new JusticiarMajorEffects());
        register(new HangedManMinorEffects());
        register(new HangedManNormalEffects());
        register(new HangedManMajorEffects());
        register(new MoonMinorEffects());
        register(new MoonNormalEffects());
        register(new MoonMajorEffects());
    }

    private CorruptionEffectRegistry() {
    }

    public static void register(CorruptionEffectProvider provider) {
        PROVIDERS.computeIfAbsent(provider.getPathway(), k -> new ArrayList<>()).add(provider);
    }

    public static List<CorruptionEffectProvider> getAll(String pathway) {
        return PROVIDERS.getOrDefault(pathway, List.of());
    }

    @Nullable
    public static CorruptionEffectProvider get(String pathway) {
        List<CorruptionEffectProvider> list = PROVIDERS.get(pathway);
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    public static void onTierChanged(LivingEntity entity, String pathway, @Nullable CorruptionTier newTier) {
        if (!(entity instanceof ServerPlayer player)) return;
        int newLevel = newTier == null ? 0 : newTier.level();
        for (CorruptionEffectProvider p : getAll(pathway)) {
            if (p.minimumTier().level() > newLevel) p.reset(player);
        }
    }

    public static void resetAll(ServerPlayer player) {
        PROVIDERS.values().forEach(list -> list.forEach(p -> p.reset(player)));
        TriggerTimers.forget(player.getUUID());
    }
}