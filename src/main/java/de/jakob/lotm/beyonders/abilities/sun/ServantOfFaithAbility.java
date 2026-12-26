package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.*;

public class ServantOfFaithAbility extends SelectableAbility {

    private static final int FERVOR_TICKS = 20 * 10;
    private static final double RADIUS = 30;

    public ServantOfFaithAbility(String id) {
        super(id, 45, "morale_boost", "purification");
        hasOptimalDistance = false;
        hasDynamicSpirituality = true;
        canBeImitated = false;
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 2500f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2500;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.servant_of_faith.fervor"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        List<LivingEntity> blessed = new ArrayList<>();
        blessed.add(entity);
        for (LivingEntity e : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), RADIUS, false, true)) {
            if (AllyUtil.areAllies(entity, e)) blessed.add(e);
        }
        for (LivingEntity e : blessed) {
            SunCombat.addIncoming(e, "servant_fervor", FERVOR_TICKS, 0f,
                    (attacker, victim, source) -> source.is(ModDamageTypes.EVIL) || (attacker != null && SunPurity.isEvil(attacker)));
            SunPurity.grantMorale(e, FERVOR_TICKS, 1);
            FxHandler.playOnBody(serverLevel, "servant_fervor", e);
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2f, 1.1f);
        level.playSound(null, entity.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 2f, 1.2f);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.hasTarget(entity) && NPCAI.health(entity) < 0.6f ? 0 : -1;
    }
}
