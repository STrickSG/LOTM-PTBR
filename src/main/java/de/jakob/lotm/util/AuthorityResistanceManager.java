package de.jakob.lotm.util;


import de.jakob.lotm.damage.ModDamageTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AuthorityResistanceManager {
    private static final Map<String, Map<ResourceKey<DamageType>, List<Float>>> resistances = new HashMap(22);

    private static Map<UUID, Integer> sequenceBuffer = new ConcurrentHashMap<>();
    private record ResistanceModifier(@Nullable ResourceKey<DamageType> damageType, float multiplier, long expireTick) {
        boolean isExpired(long now) {
            return expireTick >= 0 && now >= expireTick;
        }

        boolean appliesTo(ResourceKey<DamageType> type) {
            return damageType == null || damageType.equals(type);
        }
    }

    private static final Map<UUID, Map<String, ResistanceModifier>> modifiers = new ConcurrentHashMap<>();

    static{
        Map<ResourceKey<DamageType>, List<Float>> visionary = new HashMap<>();
        visionary.put(ModDamageTypes.LOOSING_CONTROL, List.of(0.5f, 0.7f, 0.8f, 0.9f, 0.9f));
        visionary.put(ModDamageTypes.IMAGINATION, List.of(0f, 0.5f, 0.8f, 0.9f));
        visionary.put(ModDamageTypes.MIND_BASED, List.of(0f, 0.3f, 0.5f, 0.8f, 0.9f));
        visionary.put(ModDamageTypes.UNLUCK, List.of(0.85f, 0.9f));
        resistances.put("visionary",visionary);

        Map<ResourceKey<DamageType>, List<Float>> tyrant = new HashMap<>();
        tyrant.put(ModDamageTypes.WATER, List.of(0f, 0.5f, 0.6f, 0.7f, 0.9f));
        tyrant.put(ModDamageTypes.LIGHTNING, List.of(0f, 0.3f, 0.4f, 0.7f, 0.9f));
        tyrant.put(ModDamageTypes.WIND, List.of(0f, 0.5f, 0.6f, 0.7f, 0.9f));
        tyrant.put(ModDamageTypes.FIRE, List.of(0.6f, 0.7f, 0.8f));
        tyrant.put(ModDamageTypes.IMPACT, List.of(0.7f, 0.75f, 0.8f, 0.85f, 0.9f));
        tyrant.put(ModDamageTypes.SPACE_DESTRUCTION, List.of(0.8f, 0.85f, 0.9f));
        visionary.put(ModDamageTypes.UNLUCK, List.of(0.5f, 0.7f, 0.8f));
        resistances.put("tyrant", tyrant);

        Map<ResourceKey<DamageType>, List<Float>> wof = new HashMap<>();
        wof.put(ModDamageTypes.WATER, List.of(1.2f, 1.2f, 1.2f, 1.2f, 1.2f));
        wof.put(ModDamageTypes.LIGHTNING, List.of(1.2f, 1.2f, 1.2f, 1.2f, 1.2f));
        wof.put(ModDamageTypes.WIND, List.of(1.2f, 1.2f, 1.2f, 1.2f, 1.2f));
        wof.put(ModDamageTypes.FIRE, List.of(1.2f, 1.2f, 1.2f, 1.2f, 1.2f));
        wof.put(ModDamageTypes.IMPACT, List.of(1.0f, 1.1f, 1.1f, 1.2f, 1.2f));
        wof.put(ModDamageTypes.UNLUCK, List.of(0f, 0.3f, 0.5f, 0.7f, 0.8f));
        wof.put(ModDamageTypes.SPIRITUAL, List.of(0.2f, 0.4f, 0.55f, 0.7f, 0.8f));
        wof.put(ModDamageTypes.LOOSING_CONTROL, List.of(0.5f, 0.7f, 0.8f, 0.9f, 0.9f));
        resistances.put("wheel_of_fortune", wof);

        Map<ResourceKey<DamageType>, List<Float>> sun = new HashMap<>();
        sun.put(ModDamageTypes.LIGHT, List.of(0f, 0.5f, 0.6f, 0.7f, 0.9f));
        sun.put(ModDamageTypes.PURIFICATION, List.of(0f, 0.5f, 0.6f, 0.7f, 0.9f));
        sun.put(ModDamageTypes.FAITH, List.of(0.3f, 0.6f, 0.7f, 0.8f, 0.9f));
        sun.put(ModDamageTypes.ORDER, List.of(0.5f, 0.7f, 0.75f, 0.8f, 0.9f));
        sun.put(ModDamageTypes.EVIL_BASED, List.of(0.4f, 0.6f, 0.7f, 0.8f, 0.9f));
        sun.put(ModDamageTypes.HOLY_BASED, List.of(0.4f, 0.6f, 0.7f, 0.8f, 0.9f));
        sun.put(ModDamageTypes.CORRUPTION, List.of(0.25f, 0.25f, 0.25f));
        resistances.put("sun", sun);

        Map<ResourceKey<DamageType>, List<Float>> hunter = new HashMap<>();
        hunter.put(ModDamageTypes.MIND_BASED, List.of(0.65f, 0.70f, 0.75f, 0.85f, 0.9f));
        hunter.put(ModDamageTypes.IMAGINATION, List.of(1f, 1f, 1f, 1f, 1f));
        hunter.put(ModDamageTypes.FIRE, List.of(0f, 0.3f, 0.4f, 0.6f, 0.7f, 0.85f, 0.9f, 0.95f));
        hunter.put(ModDamageTypes.SOUL_FIRE, List.of(0f, 0.4f, 0.5f, 0.7f, 0.9f));
        hunter.put(ModDamageTypes.BLACK_FLAME, List.of(0.f, 0.4f, 0.5f, 0.7f, 0.9f));
        hunter.put(ModDamageTypes.PROVOCATION, List.of(0f, 0.4f, 0.5f, 0.7f, 0.9f));
        hunter.put(ModDamageTypes.WATER, List.of(0.6f, 0.7f, 0.8f));
        hunter.put(ModDamageTypes.LIGHTNING, List.of(0.6f, 0.7f, 0.8f));
        hunter.put(ModDamageTypes.WIND, List.of(0.6f, 0.7f, 0.8f));
        hunter.put(ModDamageTypes.SPIRITUAL, List.of(1.3f, 1.3f, 1.3f, 1.3f, 1.3f, 1.3f, 1.3f, 1.3f));
        hunter.put(ModDamageTypes.CHAOS, List.of(0.5f, 0.7f));
        resistances.put("red_priest", hunter);

        Map<ResourceKey<DamageType>, List<Float>> mother = new HashMap<>();
        mother.put(ModDamageTypes.NATURE_BASED, List.of(0.0f, 0.5f));
        mother.put(ModDamageTypes.PHYSICAL_BASED, List.of(0.3f, 0.5f));
        mother.put(ModDamageTypes.SOUL_BASED, List.of(0.3f, 0.5f));
        mother.put(ModDamageTypes.NATURE_WRATH, List.of(0.0f, 0.5f, 0.6f, 0.7f, 0.9f));
        mother.put(ModDamageTypes.TRIAL_OF_DEATH, List.of(0.0f, 0.6f, 0.7f, 0.9f));
        mother.put(ModDamageTypes.TRIAL_OF_MADNESS, List.of(0.0f, 0.6f, 0.7f));
        mother.put(ModDamageTypes.RETURN_TO_EARTH, List.of(0.0f, 0.6f, 0.7f, 0.9f));
        mother.put(ModDamageTypes.LOOSING_CONTROL, List.of(0.5f, 0.7f, 0.9f));
        mother.put(ModDamageTypes.LIFE_DEPRIVATION, List.of(0.0f, 0.5f, 0.7f, 0.9f));
        mother.put(ModDamageTypes.MIND_BASED, List.of(1.75f, 1.5f, 1.25f));
        resistances.put("mother", mother);

        Map<ResourceKey<DamageType>, List<Float>> fool = new HashMap<>();
        fool.put(ModDamageTypes.SPIRITUAL, List.of(0.2f, 0.4f, 0.55f, 0.7f, 0.8f));
        fool.put(ModDamageTypes.PHYSICAL_BASED, List.of(1.25f, 1.25f, 1.25f, 1.25f, 1.25f, 1.25f, 1.25f));
        fool.put(ModDamageTypes.MIND_BASED, List.of(0.8f, 0.85f, 0.85f, 0.9f, 0.9f));
        fool.put(ModDamageTypes.SOUL_BASED, List.of(0.8f, 0.85f, 0.85f, 0.9f, 0.9f));
        resistances.put("fool", fool);

        Map<ResourceKey<DamageType>, List<Float>> error = new HashMap<>();
        error.put(ModDamageTypes.SPIRITUAL, List.of(0.5f, 0.6f, 0.7f, 0.8f, 0.9f));
        error.put(ModDamageTypes.PHYSICAL_BASED, List.of(1.25f, 1.25f, 1.25f, 1.25f, 1.25f, 1.25f, 1.25f));
        error.put(ModDamageTypes.MIND_BASED, List.of(0.8f, 0.85f, 0.85f, 0.9f, 0.9f));
        error.put(ModDamageTypes.CORRUPTION, List.of(0.8f, 0.8f, 0.8f, 0.8f, 0.8f, 0.8f, 0.8f));
        error.put(ModDamageTypes.SOUL_BASED, List.of(0.9f, 0.9f, 0.9f, 0.95f, 0.95f));
        resistances.put("error", error);

        Map<ResourceKey<DamageType>, List<Float>> door = new HashMap<>();
        door.put(ModDamageTypes.SPIRITUAL, List.of(0.5f, 0.6f, 0.7f, 0.8f, 0.9f));
        door.put(ModDamageTypes.PHYSICAL_BASED, List.of(1.25f, 1.25f, 1.25f, 1.25f, 1.25f, 1.25f, 1.25f));
        door.put(ModDamageTypes.MIND_BASED, List.of(0.8f, 0.85f, 0.85f, 0.9f, 0.9f));
        door.put(ModDamageTypes.SOUL_BASED, List.of(0.85f, 0.88f, 0.9f, 0.95f, 0.95f));
        door.put(ModDamageTypes.SPACE_DESTRUCTION, List.of(0f, 0.4f, 0.6f, 0.8f, 0.9f));
        resistances.put("door", door);

        Map<ResourceKey<DamageType>, List<Float>> demoness = new HashMap<>();
        demoness.put(ModDamageTypes.SOUL_FIRE, List.of(0.2f, 0.4f, 0.5f, 0.7f, 0.9f));
        demoness.put(ModDamageTypes.CHAOS, List.of(0.5f, 0.7f));
        demoness.put(ModDamageTypes.FIRE, List.of(0.3f, 0.5f, 0.6f, 0.8f, 0.9f));
        demoness.put(ModDamageTypes.PROVOCATION, List.of(0f, 0.4f, 0.5f, 0.7f, 0.9f));
        demoness.put(ModDamageTypes.HOLY_BASED, List.of(2.0f, 1.9f, 1.8f, 1.7f, 1.6f, 1.5f, 1.25f, 1.1f));
        demoness.put(ModDamageTypes.BLACK_FLAME, List.of(0f, 0.4f, 0.5f, 0.7f, 0.9f));
        demoness.put(ModDamageTypes.CURSE, List.of(0f, 0.4f, 0.5f, 0.7f, 0.9f));
        resistances.put("demoness", demoness);

        Map<ResourceKey<DamageType>, List<Float>> darkness = new HashMap<>();
        darkness.put(ModDamageTypes.SPIRITUAL, List.of(0.5f, 0.6f, 0.7f, 0.8f, 0.9f));
        darkness.put(ModDamageTypes.SOUL_BASED, List.of(0.9f, 0.95f, 0.96f, 0.97f, 0.98f));
        darkness.put(ModDamageTypes.DARKNESS, List.of(0.0f, 0.4f, 0.6f, 0.9f));
        darkness.put(ModDamageTypes.UNLUCK, List.of(0.5f, 0.6f, 0.7f, 0.8f, 0.9f));
        darkness.put(ModDamageTypes.HORROR, List.of(0.0f, 0.4f, 0.6f, 0.9f));
        darkness.put(ModDamageTypes.AWE, List.of(0.5f, 0.6f, 0.7f, 0.9f));
        darkness.put(ModDamageTypes.CORRUPTION, List.of(0.25f));
        resistances.put("darkness", darkness);


        Map<ResourceKey<DamageType>, List<Float>> justiciar = new HashMap<>();
        justiciar.put(ModDamageTypes.MIND_BASED, List.of(0.8f, 0.85f, 0.85f, 0.9f, 0.9f, 0.95f));
        resistances.put("justiciar", justiciar);

        Map<ResourceKey<DamageType>, List<Float>> death = new HashMap<>();
        death.put(ModDamageTypes.PHYSICAL_BASED, List.of(0.3f, 0.5f, 0.7f, 0.9f));
        death.put(ModDamageTypes.MIND_BASED, List.of(1.75f, 1.5f, 1.25f, 1.1f));
        death.put(ModDamageTypes.MUTATION, List.of(1f, 1f, 1f, 1f));
        death.put(ModDamageTypes.TRIAL_OF_DEATH, List.of(2.0f, 1.75f, 1.6f, 1.5f, 1.25f));
        death.put(ModDamageTypes.TRIAL_OF_MADNESS, List.of(2.0f, 1.75f, 1.6f, 1.5f, 1.25f));
        death.put(ModDamageTypes.RETURN_TO_EARTH, List.of(4.0f, 3.25f, 3.0f, 2.5f, 2.0f, 2.0f));
        death.put(ModDamageTypes.LIFE_DEPRIVATION, List.of(2.0f, 1.75f, 1.6f, 1.5f, 1.25f));
        death.put(ModDamageTypes.HOLY_BASED, List.of(2.5f, 2.25f, 2.25f, 2f, 2.0f, 2.0f, 1.5f, 1.25f, 1.1f));
        resistances.put("death", death);

        Map<ResourceKey<DamageType>, List<Float>> twilight = new HashMap<>();
        twilight.put(ModDamageTypes.PHYSICAL_BASED, List.of(0.3f, 0.5f, 0.7f, 0.9f));
        resistances.put("twilight_giant", twilight);

        Map<ResourceKey<DamageType>, List<Float>> abyss = new HashMap<>();
        abyss.put(ModDamageTypes.ABYSS, List.of(0.0f, 0.5f, 0.9f));//Seq0 is just the abyss you cant hurt yourself
        abyss.put(ModDamageTypes.PHYSICAL_BASED, List.of(0.5f, 0.5f, 0.5f));
        abyss.put(ModDamageTypes.PURIFICATION, List.of(2.3f, 2.2f, 2.1f, 2.0f, 2.0f, 1.75f, 1.5f, 1.25f, 1.1f));//Big counter
        abyss.put(ModDamageTypes.INFORMATION_DESTRUCTION, List.of(1.6f,1.4f,1.2f));
        abyss.put(ModDamageTypes.CORROSION, List.of(0.5f, 0.6f, 0.7f, 0.8f, 0.9f));
        abyss.put(ModDamageTypes.EVIL_BASED, List.of(0.4f, 0.6f, 0.7f, 0.8f, 0.9f));
        abyss.put(ModDamageTypes.PLAGUE, List.of(0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,0.5f));//Modified in passive ability
        abyss.put(ModDamageTypes.FIRE, List.of(0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,0.5f)); //Modified in passive ability
        abyss.put(ModDamageTypes.CURSE, List.of(0.5f,0.5f,0.5f,0.5f,0.5f,0.5f,0.5f)); //Modified in passive ability
        abyss.put(ModDamageTypes.FILTH, List.of(0.5f,0.7f,0.9f));//Shared with Hanged man
        abyss.put(ModDamageTypes.DEGENERATION, List.of(0.5f, 0.7f, 0.9f));//Shared with Hanged man
        abyss.put(ModDamageTypes.CORRUPTION, List.of(0.1f,0.25f, 0.5f, 1.0f, 1.25f, 1.5f,2.0f,1.8f,1.5f,1.0f));//Shared with Hanged man stronger then sun and darkness resistance to corruption
        resistances.put("abyss", abyss);

        Map<ResourceKey<DamageType>, List<Float>> hangedMan = new HashMap<>();
        hangedMan.put(ModDamageTypes.DEGENERATION, List.of(0f, 0.5f, 0.7f, 0.9f));
        hangedMan.put(ModDamageTypes.CORRUPTION, List.of(0.1f, 0.25f, 0.5f, 0.75f, 0.9f));
        hangedMan.put(ModDamageTypes.FILTH, List.of(0.5f, 0.7f, 0.9f));
        hangedMan.put(ModDamageTypes.FORSAKEN_DARKNESS, List.of(0.3f, 0.5f, 0.7f, 0.9f));
        hangedMan.put(ModDamageTypes.LOOSING_CONTROL, List.of(0.5f, 0.6f, 0.7f, 0.8f, 0.9f));
        hangedMan.put(ModDamageTypes.HOLY_BASED, List.of(1.25f, 1.25f, 1.2f, 1.15f, 1.1f, 1.1f));
        resistances.put("hanged_man", hangedMan);

        Map<ResourceKey<DamageType>, List<Float>> hermit = new HashMap<>();
        hermit.put(ModDamageTypes.INFORMATION_DESTRUCTION, List.of(0f, 0.4f, 0.6f, 0.8f, 0.9f));
        hermit.put(ModDamageTypes.SPIRITUAL, List.of(0.4f, 0.5f, 0.6f, 0.7f, 0.8f, 0.9f));
        hermit.put(ModDamageTypes.LOOSING_CONTROL, List.of(1.25f, 1.2f, 1.15f, 1.1f));
        hermit.put(ModDamageTypes.PHYSICAL_BASED, List.of(1.15f, 1.15f, 1.15f, 1.15f, 1.15f, 1.15f, 1.15f));
        resistances.put("hermit", hermit);

        Map<ResourceKey<DamageType>, List<Float>> paragon = new HashMap<>();
        paragon.put(ModDamageTypes.INFORMATION_DESTRUCTION, List.of(0.3f, 0.5f, 0.7f, 0.9f));
        paragon.put(ModDamageTypes.AWE, List.of(0.5f, 0.6f, 0.7f, 0.8f));
        paragon.put(ModDamageTypes.FAITH, List.of(0.5f, 0.6f, 0.7f, 0.8f));
        paragon.put(ModDamageTypes.DEGENERATION, List.of(0.5f, 0.6f, 0.7f, 0.8f));
        paragon.put(ModDamageTypes.MIND_BASED, List.of(0.85f, 0.9f));
        resistances.put("paragon", paragon);

        Map<ResourceKey<DamageType>, List<Float>> moon = new HashMap<>();
        moon.put(ModDamageTypes.LIFE_DEPRIVATION, List.of(0f, 0.3f, 0.5f, 0.8f, 0.9f));
        moon.put(ModDamageTypes.PLAGUE, List.of(0.3f, 0.4f, 0.5f, 0.6f, 0.7f, 0.8f, 0.9f));
        moon.put(ModDamageTypes.DARKNESS, List.of(0.5f, 0.6f, 0.7f, 0.8f));
        moon.put(ModDamageTypes.NATURE_BASED, List.of(0.5f, 0.7f));
        moon.put(ModDamageTypes.PURIFICATION, List.of(1.2f, 1.3f, 1.4f, 1.5f, 1.6f, 1.75f, 1.75f, 2f));
        moon.put(ModDamageTypes.LIGHT, List.of(1.1f, 1.2f, 1.3f, 1.4f, 1.5f, 1.5f, 1.5f, 1.5f));
        resistances.put("moon", moon);

        Map<ResourceKey<DamageType>, List<Float>> whiteTower = new HashMap<>();
        whiteTower.put(ModDamageTypes.MIND_BASED, List.of(0.5f, 0.6f, 0.7f, 0.8f, 0.85f, 0.9f));
        whiteTower.put(ModDamageTypes.LOOSING_CONTROL, List.of(0.4f, 0.5f, 0.6f, 0.7f, 0.8f, 0.9f));
        whiteTower.put(ModDamageTypes.IMAGINATION, List.of(0.5f, 0.6f, 0.7f, 0.8f));
        whiteTower.put(ModDamageTypes.INFORMATION_DESTRUCTION, List.of(0.5f, 0.7f, 0.9f));
        whiteTower.put(ModDamageTypes.UNLUCK, List.of(0.6f, 0.7f, 0.8f, 0.9f));
        whiteTower.put(ModDamageTypes.PHYSICAL_BASED, List.of(1.1f, 1.1f, 1.1f, 1.1f, 1.1f, 1.1f, 1.1f));
        resistances.put("white_tower", whiteTower);

        Map<ResourceKey<DamageType>, List<Float>> blackEmperor = new HashMap<>();
        blackEmperor.put(ModDamageTypes.ORDER, List.of(0.2f, 0.4f, 0.6f, 0.8f, 0.9f));
        blackEmperor.put(ModDamageTypes.CHAOS, List.of(0.5f, 0.6f, 0.7f, 0.8f));
        blackEmperor.put(ModDamageTypes.CORRUPTION, List.of(0.3f, 0.5f, 0.6f, 0.7f, 0.8f, 0.9f));
        blackEmperor.put(ModDamageTypes.DEGENERATION, List.of(0.4f, 0.5f, 0.6f, 0.9f));
        blackEmperor.put(ModDamageTypes.PHYSICAL_BASED, List.of(0.7f, 0.75f, 0.8f, 0.85f, 0.9f));
        resistances.put("black_emperor", blackEmperor);
    }

    public static Set<ResourceKey<DamageType>> resistanceTypes(String path) {
        Map<ResourceKey<DamageType>, List<Float>> pathRes = resistances.get(path);
        if (pathRes == null) return Set.of();
        return Set.copyOf(pathRes.keySet());
    }

    private static float weakestResistance(Map<ResourceKey<DamageType>, List<Float>> pathRes, int seq) {
        float weakest = 1f;
        for (List<Float> list : pathRes.values()) {
            if (list != null && seq >= 0 && seq < list.size()) weakest = Math.max(weakest, list.get(seq));
        }
        return weakest;
    }

    public static float tableResistance(String path, ResourceKey<DamageType> type, int seq) {
        Map<ResourceKey<DamageType>, List<Float>> pathRes = resistances.get(path);
        if (pathRes == null || type == null) return 1f;
        if (type == ModDamageTypes.DESTRUCTION) return weakestResistance(pathRes, seq);
        List<Float> list = pathRes.get(type);
        if (list == null || seq < 0 || seq >= list.size()) return 1f;
        return list.get(seq);
    }

    public static Set<String> authorities(ResourceKey<DamageType> type) {
        float best = 1f;
        Set<String> owners = new HashSet<>();
        for (String path : resistances.keySet()) {
            float value = tableResistance(path, type, 0);
            if (value >= 1f) continue;
            if (value < best) {
                best = value;
                owners.clear();
                owners.add(path);
            } else if (value == best) {
                owners.add(path);
            }
        }
        return owners;
    }

    public static float getResistance(DamageSource source, String path, int seq){
        var pathRes = resistances.get(path);
        if(pathRes == null){
            return 1f;
        }

        if (source.is(ModDamageTypes.DESTRUCTION)) {
            return weakestResistance(pathRes, seq);
        }

        var listRes = pathRes.get(source.typeHolder().unwrapKey().orElseThrow());
        if(listRes == null){

            if (source.is(ModDamageTypes.MIND)) {
                listRes = pathRes.get(ModDamageTypes.MIND_BASED);
            } else if (source.is(ModDamageTypes.PHYSICAL)) {
                listRes = pathRes.get(ModDamageTypes.PHYSICAL_BASED);
            } else if (source.is(ModDamageTypes.SOUL)) {
                listRes = pathRes.get(ModDamageTypes.SOUL_BASED);
            }

            List<Float> buff = null;

            if (source.is(ModDamageTypes.HOLY)) {
               buff = pathRes.get(ModDamageTypes.HOLY_BASED);
            } else if (source.is(ModDamageTypes.EVIL)) {
                buff = pathRes.get(ModDamageTypes.EVIL_BASED);
            }else if(source.is(ModDamageTypes.NATURE)){
                buff = pathRes.get(ModDamageTypes.NATURE_BASED);
            }

            if(listRes == null)
                listRes = buff;

            if(listRes == null){
                return 1f;
            }
        }

        if(seq + 1 > listRes.size()){
            return 1f;
        }

        return listRes.get(seq);
    }

    /** Applies to ALL damage types. Multiplies the final damage multiplier (0.5 = take half damage). */
    public static void addModifier(LivingEntity entity, String id, float multiplier) {
        putModifier(entity, id, new ResistanceModifier(null, multiplier, -1));
    }

    /** Applies only to the given damage type. */
    public static void addModifier(LivingEntity entity, String id, ResourceKey<DamageType> type, float multiplier) {
        putModifier(entity, id, new ResistanceModifier(type, multiplier, -1));
    }

    public static void addModifierWithTimeLimit(LivingEntity entity, String id, float multiplier, long millis) {
        putModifier(entity, id, new ResistanceModifier(null, multiplier, expiry(entity, millis)));
    }

    public static void addModifierWithTimeLimit(LivingEntity entity, String id, ResourceKey<DamageType> type, float multiplier, long millis) {
        putModifier(entity, id, new ResistanceModifier(type, multiplier, expiry(entity, millis)));
    }

    public static void removeModifier(LivingEntity entity, String id) {
        Map<String, ResistanceModifier> map = modifiers.get(entity.getUUID());
        if (map == null) return;
        map.remove(id);
        if (map.isEmpty()) modifiers.remove(entity.getUUID());
    }

    public static void clearModifiers(LivingEntity entity) {
        modifiers.remove(entity.getUUID());
    }

    private static long expiry(LivingEntity entity, long millis) {
        return entity.level().getGameTime() + (millis / 50);
    }

    private static void putModifier(LivingEntity entity, String id, ResistanceModifier modifier) {
        modifiers.computeIfAbsent(entity.getUUID(), k -> new ConcurrentHashMap<>()).put(id, modifier);
    }

    private static float getModifierMultiplier(LivingEntity entity, ResourceKey<DamageType> type) {
        Map<String, ResistanceModifier> map = modifiers.get(entity.getUUID());
        if (map == null) return 1f;

        long now = entity.level().getGameTime();
        float result = 1f;

        for (var it = map.values().iterator(); it.hasNext(); ) {
            ResistanceModifier m = it.next();
            if (m.isExpired(now)) {
                it.remove(); // lazy cleanup
                continue;
            }
            if (m.appliesTo(type)) {
                result *= m.multiplier();
            }
        }
        return result;
    }

    public static float getResistance(LivingEntity entity, DamageSource source, String path, int seq) {
        float base = getResistance(source, path, seq);
        var key = source.typeHolder().unwrapKey().orElse(null);
        if (key == null) return base;
        return base * getModifierMultiplier(entity, key);
    }

    public static float getResistance(LivingEntity entity, ResourceKey<DamageType> type, String path, int seq) {
        float base = tableResistance(path, type, seq);
        return base * getModifierMultiplier(entity, type);
    }

    public static void addToBuffer(LivingEntity entity, Integer seq){
        sequenceBuffer.put(entity.getUUID(), seq);
    }

    public static void removeFromBuffer(LivingEntity entity){
        sequenceBuffer.remove(entity.getUUID());
    }

    public static int getFromBuffer(LivingEntity entity){
        if(!sequenceBuffer.containsKey(entity.getUUID()))
            return BeyonderData.getSequence(entity);

        return sequenceBuffer.get(entity.getUUID());
    }
}
