package de.jakob.lotm.entity.custom.animated;

import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.forsaken_land.ShadowSwallowingPythonEntity;
import de.jakob.lotm.entity.custom.spirits.ThousandEyedEvilEntity;
import de.jakob.lotm.entity.custom.treant.TreantEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

import java.util.List;
import java.util.function.Supplier;

public final class BbMobs {

    public static final List<String> MODEL_IDS = List.of(
            "shadow_swallowing_python", "thousand_eyed_evil",
            "treant_base", "treant_priest", "treant_mist", "treant_flame_red", "treant_dark",
            "treant_high_priest", "treant_elder", "treant_king");

    public static List<Supplier<EntityType<TreantEntity>>> treants() {
        return List.of(ModEntities.TREANT, ModEntities.TREANT_PRIEST, ModEntities.MIST_TREANT, ModEntities.FLAME_TREANT,
                ModEntities.DARK_TREANT, ModEntities.TREANT_HIGH_PRIEST, ModEntities.ELDER_TREANT, ModEntities.TREANT_KING);
    }

    public static final TreantEntity.Kind[] TREANT_KINDS = {
            TreantEntity.Kind.BASE, TreantEntity.Kind.PRIEST, TreantEntity.Kind.MIST, TreantEntity.Kind.FLAME,
            TreantEntity.Kind.DARK, TreantEntity.Kind.HIGH_PRIEST, TreantEntity.Kind.ELDER, TreantEntity.Kind.KING};

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SHADOW_SWALLOWING_PYTHON.get(), ShadowSwallowingPythonEntity.createAttributes().build());
        event.put(ModEntities.THOUSAND_EYED_EVIL.get(), ThousandEyedEvilEntity.createAttributes().build());
        List<Supplier<EntityType<TreantEntity>>> treants = treants();
        for (int i = 0; i < treants.size(); i++) {
            event.put(treants.get(i).get(), TREANT_KINDS[i].attributes().build());
        }
    }

    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(ModEntities.SHADOW_SWALLOWING_PYTHON.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ShadowSwallowingPythonEntity::checkPythonSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.THOUSAND_EYED_EVIL.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ThousandEyedEvilEntity::checkEyeSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        for (Supplier<EntityType<TreantEntity>> treant : treants()) {
            event.register(treant.get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, TreantEntity::checkTreantSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    private BbMobs() {}
}
