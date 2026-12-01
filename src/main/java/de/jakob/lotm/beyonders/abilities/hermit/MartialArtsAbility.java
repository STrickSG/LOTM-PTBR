package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class MartialArtsAbility extends SelectableAbility {

    public static final int NONE = 0;
    public static final int BOXING = 1;
    public static final int BLADE = 2;
    public static final int GRAPPLING = 3;

    public MartialArtsAbility(String id) {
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
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 15;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.martial_arts.boxing",
                "ability.lotmcraft.martial_arts.blade",
                "ability.lotmcraft.martial_arts.grappling"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int stance = index + 1;
        var data = HermitUtil.data(entity);
        if (data.stance() == stance) {
            data.setStance(NONE);
            HermitUtil.message(entity, "lotm.hermit.stance_dropped");
            level.playSound(null, entity.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8f, 0.8f);
        } else {
            data.setStance(stance);
            HermitUtil.message(entity, "lotm.hermit.stance_taken", net.minecraft.network.chat.Component.translatable(getAllAbilityNames()[index]));
            FxHandler.playAtFeet(serverLevel, "hermit_stance", entity, 1);
            level.playSound(null, entity.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8f, 0.7f);
        }
        HermitUtil.sync(entity);
    }
}
