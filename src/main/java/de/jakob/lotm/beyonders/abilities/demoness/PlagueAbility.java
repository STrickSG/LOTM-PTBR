package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.Affliction;
import de.jakob.lotm.entity.goals.NPCAI;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class PlagueAbility extends SelectableAbility {

    private static final Affliction.Type[] TYPES = {Affliction.Type.SAPPING, Affliction.Type.RIGIDITY, Affliction.Type.FLESH};

    public PlagueAbility(String id) {
        super(id, 3, "plague", "disease");
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 4));
    }

    @Override
    public float getSpiritualityCost() {
        return 150;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.plague.sapping",
                "ability.lotmcraft.plague.rigidity",
                "ability.lotmcraft.plague.flesh"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel) || selectedAbility < 0 || selectedAbility >= TYPES.length) return;
        PlagueToggleAbility.choose(serverLevel, entity, TYPES[selectedAbility], null, this);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.worthy(entity, 40) || PlagueToggleAbility.activeType(entity) != null) return -1;
        return npcPick(entity, 0, 1, 2);
    }
}
